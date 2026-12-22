package com.wudaifinance.market.repository;

import com.wudaifinance.market.api.Bar;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.util.*;

@Repository
public class BarStore {
    private final JdbcTemplate jdbc;

    public BarStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 整段替换而不是增量追加：拆股后数据商会调整全部历史价格，新旧混用会出现假跳空。 */
    @Transactional
    public void replace(Long instrumentId, List<Bar> bars) {
        jdbc.update("delete from daily_bar where instrument_id = ?", instrumentId);
        jdbc.batchUpdate("insert into daily_bar (instrument_id, trade_date, open, high, low, close, volume) values (?,?,?,?,?,?,?)",
                bars, 500, (ps, b) -> {
                    ps.setLong(1, instrumentId);
                    ps.setDate(2, Date.valueOf(b.date()));
                    ps.setDouble(3, b.open());
                    ps.setDouble(4, b.high());
                    ps.setDouble(5, b.low());
                    ps.setDouble(6, b.close());
                    ps.setLong(7, b.volume());
                });
    }

    public List<Bar> load(Long instrumentId) {
        return jdbc.query("select * from daily_bar where instrument_id = ? order by trade_date", (rs, n) -> map(rs), instrumentId);
    }

    /** 每只证券最近 n 根日线，按日期升序。 */
    public Map<Long, List<Bar>> loadRecent(int n) {
        Map<Long, List<Bar>> out = new HashMap<>();
        jdbc.query("""
                select b.* from instrument i cross join lateral (
                  select * from daily_bar d where d.instrument_id = i.id order by trade_date desc limit ?
                ) b where i.active order by b.instrument_id, b.trade_date""",
                rs -> {
                    out.computeIfAbsent(rs.getLong("instrument_id"), k -> new ArrayList<>()).add(map(rs));
                }, n);
        return out;
    }

    private static Bar map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Bar(rs.getDate("trade_date").toLocalDate(), rs.getDouble("open"), rs.getDouble("high"),
                rs.getDouble("low"), rs.getDouble("close"), rs.getLong("volume"));
    }
}
