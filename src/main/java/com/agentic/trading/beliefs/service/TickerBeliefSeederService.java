package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Ensures every NIFTY symbol exposed by the propagation graph has a
 * ticker_belief_states row so agents can mutate it. Without this, agents
 * that iterate findActiveWithinHours() see an empty list until a news
 * mutation creates the row.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TickerBeliefSeederService {

    private final TickerBeliefStateRepository tickerRepo;

    private static final Map<String, String> SECTOR_BY_SYMBOL = buildSectorMap();

    @Scheduled(initialDelay = 5_000, fixedDelay = Long.MAX_VALUE)
    @Transactional
    public void seed() {
        int created = 0;
        for (Map.Entry<String, String> e : SECTOR_BY_SYMBOL.entrySet()) {
            if (tickerRepo.findBySymbol(e.getKey()).isPresent()) continue;
            TickerBeliefState s = new TickerBeliefState();
            s.setSymbol(e.getKey());
            s.setSectorName(e.getValue());
            tickerRepo.save(s);
            created++;
        }
        if (created > 0) log.info("[SEED] created {} ticker belief rows", created);
    }

    private static Map<String, String> buildSectorMap() {
        Map<String, String> m = new HashMap<>();
        for (String s : new String[]{"TCS","INFY","WIPRO","HCLTECH","LTIM","TECHM"}) m.put(s, "IT");
        for (String s : new String[]{"PERSISTENT","COFORGE","MPHASIS","LTTS"}) m.put(s, "IT");
        m.put("COLPAL", "FMCG");
        m.put("IRCON", "INFRA");
        for (String s : new String[]{"HDFCBANK","ICICIBANK","AXISBANK","KOTAKBANK","SBIN","INDUSINDBK"}) m.put(s, "BANKING");
        for (String s : new String[]{"SUNPHARMA","DIVISLAB","DRREDDY","CIPLA"}) m.put(s, "PHARMA");
        for (String s : new String[]{"MARUTI","TATAMOTORS","EICHERMOT","BAJAJ-AUTO","HEROMOTOCO"}) m.put(s, "AUTO");
        for (String s : new String[]{"TATASTEEL","JSWSTEEL","HINDALCO"}) m.put(s, "METAL");
        for (String s : new String[]{"RELIANCE","ONGC","BPCL"}) m.put(s, "ENERGY");
        for (String s : new String[]{"HINDUNILVR","ITC","NESTLEIND","BRITANNIA"}) m.put(s, "FMCG");
        for (String s : new String[]{"LT","ULTRACEMCO"}) m.put(s, "INFRA");
        return m;
    }
}
