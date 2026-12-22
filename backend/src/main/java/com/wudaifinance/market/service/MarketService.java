package com.wudaifinance.market.service;

import com.wudaifinance.account.api.CurrentUser;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.exception.NotFoundException;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.api.InstrumentInfo;
import com.wudaifinance.market.api.Instruments;
import com.wudaifinance.market.client.MarketDataProvider;
import com.wudaifinance.market.config.MarketProperties;
import com.wudaifinance.market.dto.InstrumentAdminResponse;
import com.wudaifinance.market.dto.QuoteResponse;
import com.wudaifinance.market.entity.Instrument;
import com.wudaifinance.market.repository.BarStore;
import com.wudaifinance.market.repository.InstrumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MarketService implements Instruments {
    private static final Logger log = LoggerFactory.getLogger(MarketService.class);
    private final InstrumentRepository instruments;
    private final BarStore bars;
    private final CurrentUser currentUser;
    private final JdbcClient jdbc;
    private final MarketProperties props;
    private final Map<String, MarketDataProvider> providers;
    private final ReentrantLock syncing = new ReentrantLock();

    public MarketService(InstrumentRepository instruments, BarStore bars, CurrentUser currentUser,
                         JdbcClient jdbc, MarketProperties props, List<MarketDataProvider> providers) {
        this.instruments = instruments;
        this.bars = bars;
        this.currentUser = currentUser;
        this.jdbc = jdbc;
        this.props = props;
        this.providers = providers.stream().collect(Collectors.toMap(MarketDataProvider::id, Function.identity()));
        if (!this.providers.containsKey(props.provider())) {
            throw new IllegalStateException("未知的行情来源：" + props.provider());
        }
    }

    @Override
    public InstrumentInfo require(Long id) {
        Instrument i = instruments.findById(id).orElseThrow(() -> new NotFoundException("证券不存在"));
        return new InstrumentInfo(i.getId(), i.getSymbol(), i.getName());
    }

    @Override
    public Map<Long, String> labels() {
        return instruments.findAll().stream().collect(Collectors.toMap(Instrument::getId, i -> i.getSymbol() + " " + i.getName()));
    }

    @Transactional(readOnly = true)
    public List<QuoteResponse> quotes() {
        Set<Long> watched = new HashSet<>(jdbc.sql("select instrument_id from watch_item where user_id = ?")
                .param(currentUser.id()).query(Long.class).list());
        Map<Long, List<Bar>> recent = bars.loadRecent(30);
        return instruments.findByActiveTrueOrderBySymbol().stream()
                .map(i -> quote(i, recent.getOrDefault(i.getId(), List.of()), watched.contains(i.getId()))).toList();
    }

    private static QuoteResponse quote(Instrument i, List<Bar> b, boolean watched) {
        Bar last = b.isEmpty() ? null : b.getLast();
        Double prev = b.size() < 2 ? null : b.get(b.size() - 2).close();
        return new QuoteResponse(i.getId(), i.getSymbol(), i.getExchange(), i.getName(), i.getCurrency(), i.getProvider().equals("demo"), watched,
                last == null ? null : last.date(), last == null ? null : last.close(),
                prev == null ? null : last.close() - prev, prev == null ? null : (last.close() / prev - 1) * 100,
                b.stream().map(Bar::close).toList());
    }

    public void watch(Long id) {
        require(id);
        jdbc.sql("insert into watch_item (user_id, instrument_id) values (?, ?) on conflict do nothing")
                .params(currentUser.id(), id).update();
    }

    public void unwatch(Long id) {
        jdbc.sql("delete from watch_item where user_id = ? and instrument_id = ?").params(currentUser.id(), id).update();
    }

    public boolean isEmpty() {
        return instruments.count() == 0;
    }

    public List<InstrumentAdminResponse> listForAdmin() {
        return instruments.findByActiveTrueOrderBySymbol().stream().map(InstrumentAdminResponse::from).toList();
    }

    /** 新增证券时立即取一次行情，取不到就不保存，避免留下输错的代码。 */
    public InstrumentAdminResponse add(String rawSymbol, String rawExchange, String name, String currency) {
        String symbol = rawSymbol.trim().toUpperCase(Locale.ROOT), exchange = rawExchange.trim().toUpperCase(Locale.ROOT);
        if (instruments.existsBySymbolAndExchange(symbol, exchange)) throw new ConflictException("该证券已存在");
        Instrument i = new Instrument();
        i.setSymbol(symbol);
        i.setExchange(exchange);
        i.setName(name.trim());
        i.setCurrency(currency.trim());
        i.setProvider(props.provider());
        List<Bar> data;
        try {
            data = providers.get(i.getProvider()).fetchDaily(i);
        } catch (RuntimeException e) {
            throw new InvalidRequestException("无法获取该证券的行情：" + Texts.errorOf(e));
        }
        i.setSyncedAt(Instant.now());
        instruments.save(i);
        bars.replace(i.getId(), data);
        return InstrumentAdminResponse.from(i);
    }

    /** 默认 UTC 22:30，即美股收盘之后。 */
    @Scheduled(cron = "${wudai.market.sync-cron:0 30 22 * * *}", zone = "UTC")
    public void syncAll() {
        if (!syncing.tryLock()) return;
        try {
            for (Instrument i : instruments.findByActiveTrueOrderBySymbol()) {
                try {
                    bars.replace(i.getId(), providers.get(i.getProvider()).fetchDaily(i));
                    i.setSyncedAt(Instant.now());
                    i.setSyncError(null);
                } catch (RuntimeException e) {
                    log.warn("同步 {} 失败：{}", i.getSymbol(), Texts.errorOf(e));
                    i.setSyncError(Texts.errorOf(e));
                }
                instruments.save(i);
                if (!i.getProvider().equals("demo")) Thread.sleep(props.requestInterval());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            syncing.unlock();
        }
    }
}
