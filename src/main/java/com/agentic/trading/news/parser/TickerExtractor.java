package com.agentic.trading.news.parser;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts NSE/BSE ticker symbols from text. Uses a static NIFTY-50 dictionary
 * + well-known company-name aliases. Phase 14 LLM extraction layers on top.
 */
@Service
public class TickerExtractor {

    private static final Set<String> KNOWN_SYMBOLS = Set.of(
        "RELIANCE","TCS","HDFCBANK","INFY","ICICIBANK",
        "HINDUNILVR","ITC","SBIN","BAJFINANCE","BHARTIARTL",
        "KOTAKBANK","AXISBANK","LT","HCLTECH","WIPRO",
        "ASIANPAINT","MARUTI","SUNPHARMA","TITAN","ULTRACEMCO",
        "ADANIENT","ADANIPORTS","ONGC","NTPC","POWERGRID",
        "TATAMOTORS","TATASTEEL","TECHM","NESTLEIND","COALINDIA",
        "JSWSTEEL","M&M","BAJAJFINSV","DIVISLAB","DRREDDY",
        "EICHERMOT","GRASIM","HEROMOTOCO","INDUSINDBK","BPCL",
        "BRITANNIA","CIPLA","HDFCLIFE","SBILIFE","UPL",
        "APOLLOHOSP","BAJAJ-AUTO","HINDALCO","TATACONSUM","LTIM",
        "PERSISTENT","COFORGE","MPHASIS","LTTS","COLPAL","IRCON"
    );

    private static final Map<String, String> NAME_TO_TICKER;
    static {
        Map<String, String> m = new HashMap<>();
        m.put("reliance industries", "RELIANCE");
        m.put("reliance", "RELIANCE");
        m.put("tata consultancy", "TCS");
        m.put("tata consultancy services", "TCS");
        m.put("infosys", "INFY");
        m.put("hdfc bank", "HDFCBANK");
        m.put("icici bank", "ICICIBANK");
        m.put("bharti airtel", "BHARTIARTL");
        m.put("airtel", "BHARTIARTL");
        m.put("wipro", "WIPRO");
        m.put("hcl technologies", "HCLTECH");
        m.put("hcl tech", "HCLTECH");
        m.put("kotak mahindra", "KOTAKBANK");
        m.put("kotak mahindra bank", "KOTAKBANK");
        m.put("axis bank", "AXISBANK");
        m.put("state bank of india", "SBIN");
        m.put("sbi", "SBIN");
        m.put("maruti suzuki", "MARUTI");
        m.put("tata motors", "TATAMOTORS");
        m.put("tata steel", "TATASTEEL");
        m.put("sun pharma", "SUNPHARMA");
        m.put("sun pharmaceutical", "SUNPHARMA");
        m.put("hindustan unilever", "HINDUNILVR");
        m.put("hul", "HINDUNILVR");
        m.put("itc", "ITC");
        m.put("bajaj finance", "BAJFINANCE");
        m.put("bajaj finserv", "BAJAJFINSV");
        m.put("larsen & toubro", "LT");
        m.put("larsen and toubro", "LT");
        m.put("l&t", "LT");
        m.put("asian paints", "ASIANPAINT");
        m.put("titan company", "TITAN");
        m.put("titan", "TITAN");
        m.put("ultratech cement", "ULTRACEMCO");
        m.put("adani enterprises", "ADANIENT");
        m.put("adani ports", "ADANIPORTS");
        m.put("ongc", "ONGC");
        m.put("oil and natural gas", "ONGC");
        m.put("ntpc", "NTPC");
        m.put("power grid", "POWERGRID");
        m.put("power grid corporation", "POWERGRID");
        m.put("tech mahindra", "TECHM");
        m.put("nestle india", "NESTLEIND");
        m.put("nestle", "NESTLEIND");
        m.put("coal india", "COALINDIA");
        m.put("jsw steel", "JSWSTEEL");
        m.put("mahindra & mahindra", "M&M");
        m.put("mahindra and mahindra", "M&M");
        m.put("divi's laboratories", "DIVISLAB");
        m.put("divis lab", "DIVISLAB");
        m.put("dr reddy", "DRREDDY");
        m.put("dr. reddy", "DRREDDY");
        m.put("dr reddy's", "DRREDDY");
        m.put("eicher motors", "EICHERMOT");
        m.put("grasim industries", "GRASIM");
        m.put("grasim", "GRASIM");
        m.put("hero motocorp", "HEROMOTOCO");
        m.put("indusind bank", "INDUSINDBK");
        m.put("bpcl", "BPCL");
        m.put("bharat petroleum", "BPCL");
        m.put("britannia", "BRITANNIA");
        m.put("britannia industries", "BRITANNIA");
        m.put("cipla", "CIPLA");
        m.put("hdfc life", "HDFCLIFE");
        m.put("sbi life", "SBILIFE");
        m.put("upl", "UPL");
        m.put("apollo hospitals", "APOLLOHOSP");
        m.put("bajaj auto", "BAJAJ-AUTO");
        m.put("hindalco", "HINDALCO");
        m.put("hindalco industries", "HINDALCO");
        m.put("tata consumer", "TATACONSUM");
        m.put("tata consumer products", "TATACONSUM");
        m.put("lt infotech", "LTIM");
        m.put("ltimindtree", "LTIM");
        m.put("vodafone idea", "IDEA");
        m.put("vi", "IDEA");
        m.put("paytm", "PAYTM");
        m.put("one97", "PAYTM");
        m.put("one97 communications", "PAYTM");
        m.put("oracle financial", "OFSS");
        m.put("oracle financial services", "OFSS");
        m.put("zomato", "ZOMATO");
        m.put("vedanta", "VEDL");
        m.put("tata power", "TATAPOWER");
        m.put("ioc", "IOC");
        m.put("indian oil", "IOC");
        m.put("indian oil corporation", "IOC");
        m.put("bank of baroda", "BANKBARODA");
        m.put("punjab national bank", "PNB");
        m.put("pnb", "PNB");
        m.put("canara bank", "CANBK");
        m.put("irctc", "IRCTC");
        m.put("lici", "LICI");
        m.put("lic", "LICI");
        m.put("life insurance corporation", "LICI");
        m.put("hal", "HAL");
        m.put("hindustan aeronautics", "HAL");
        m.put("persistent systems", "PERSISTENT");
        m.put("persistent", "PERSISTENT");
        m.put("coforge", "COFORGE");
        m.put("mphasis", "MPHASIS");
        m.put("lnt technology services", "LTTS");
        m.put("l&t technology services", "LTTS");
        m.put("colgate palmolive", "COLPAL");
        m.put("colgate-palmolive", "COLPAL");
        m.put("colgate", "COLPAL");
        m.put("ircon international", "IRCON");
        m.put("ircon", "IRCON");
        NAME_TO_TICKER = Map.copyOf(m);
    }

    private static final Pattern TOKEN = Pattern.compile("(?:NSE:|BSE:)?\\b([A-Z]{3,15})\\b");

    public List<String> extract(String text) {
        if (text == null || text.isEmpty()) return List.of();
        String lower = text.toLowerCase();
        Set<String> found = new LinkedHashSet<>();
        NAME_TO_TICKER.forEach((name, ticker) -> { if (lower.contains(name)) found.add(ticker); });
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            String c = m.group(1);
            if (KNOWN_SYMBOLS.contains(c)) found.add(c);
        }
        return new ArrayList<>(found);
    }

    /**
     * Resolves a raw ticker string (possibly a company name or LLM output)
     * to its canonical NSE symbol. Returns the original uppercased string
     * if no alias matches but it is a known symbol, or null if unknown.
     */
    public String resolve(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String upper = raw.trim().toUpperCase();
        if (upper.endsWith(".NS")) upper = upper.substring(0, upper.length() - 3);
        if (upper.endsWith(".BO")) upper = upper.substring(0, upper.length() - 3);
        if (KNOWN_SYMBOLS.contains(upper)) return upper;
        String alias = NAME_TO_TICKER.get(raw.trim().toLowerCase());
        return alias != null ? alias : null;
    }
}
