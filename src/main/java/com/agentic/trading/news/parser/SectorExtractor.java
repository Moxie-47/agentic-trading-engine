package com.agentic.trading.news.parser;

import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Keyword-based sector tagger. Maps detected keywords to the canonical sector
 * names matching V5 sector_belief_states.
 */
@Service
public class SectorExtractor {

    private static final Map<String, List<String>> SECTOR_KEYWORDS = Map.ofEntries(
        Map.entry("IT",       List.of("it sector", "technology", "infosys", "tcs", "wipro", "hcl tech", "software services")),
        Map.entry("BANKING",  List.of("bank", "banking", "lending", "credit", "rbi", "npa", "deposit", "loan")),
        Map.entry("PHARMA",   List.of("pharma", "pharmaceutical", "drug", "fda", "biotech", "vaccine")),
        Map.entry("AUTO",     List.of("auto", "automobile", "passenger vehicle", "two-wheeler", "ev", "electric vehicle")),
        Map.entry("INFRA",    List.of("infrastructure", "construction", "cement", "highway", "road project")),
        Map.entry("ENERGY",   List.of("oil", "gas", "energy", "petroleum", "lng", "crude")),
        Map.entry("FMCG",     List.of("fmcg", "consumer goods", "hindustan unilever", "itc", "nestle", "britannia")),
        Map.entry("METAL",    List.of("metal", "steel", "aluminium", "copper", "iron ore", "mining")),
        Map.entry("REALTY",   List.of("real estate", "realty", "property", "housing"))
    );

    public List<String> extract(String text) {
        if (text == null || text.isEmpty()) return List.of();
        String lower = text.toLowerCase();
        Set<String> matched = new LinkedHashSet<>();
        SECTOR_KEYWORDS.forEach((sector, kws) -> {
            for (String kw : kws) {
                if (lower.contains(kw)) { matched.add(sector); break; }
            }
        });
        return new ArrayList<>(matched);
    }
}
