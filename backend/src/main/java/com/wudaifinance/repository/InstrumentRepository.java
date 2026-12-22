package com.wudaifinance.repository;

import com.wudaifinance.entity.Instrument;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InstrumentRepository extends JpaRepository<Instrument, Long> {
    List<Instrument> findByActiveTrueOrderBySymbol();

    boolean existsBySymbolAndExchange(String symbol, String exchange);
}
