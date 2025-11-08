/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 *
 * This helper generates synthetic shipment data to feed the crosstab
 * report (ShipmentsReport.jrxml) via JRMapCollectionDataSource.
 */
package datasource;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;

public class ShipmentsDataFactory {

    private static final Map<String, String> COUNTRY_AREA = new HashMap<>();
    private static final Map<String, String[]> COUNTRY_REGIONS = new HashMap<>();
    private static final Map<String, String[]> REGION_CITIES = new HashMap<>();

    static {
        // Americas
        COUNTRY_AREA.put("USA", "Americas");
        COUNTRY_AREA.put("Canada", "Americas");
        COUNTRY_AREA.put("Brazil", "Americas");
        COUNTRY_AREA.put("Mexico", "Americas");

        COUNTRY_REGIONS.put("USA", new String[]{"West", "Midwest", "South", "Northeast"});
        COUNTRY_REGIONS.put("Canada", new String[]{"West", "Prairies", "Ontario", "Quebec"});
        COUNTRY_REGIONS.put("Brazil", new String[]{"North", "Northeast", "Southeast", "South"});
        COUNTRY_REGIONS.put("Mexico", new String[]{"North", "Central", "South"});

        REGION_CITIES.put("West", new String[]{"Seattle", "San Francisco", "Los Angeles", "San Diego"});
        REGION_CITIES.put("Midwest", new String[]{"Chicago", "Detroit", "Minneapolis", "Kansas City"});
        REGION_CITIES.put("South", new String[]{"Dallas", "Houston", "Atlanta", "Miami"});
        REGION_CITIES.put("Northeast", new String[]{"Boston", "New York", "Philadelphia", "Baltimore"});

        REGION_CITIES.put("Prairies", new String[]{"Calgary", "Edmonton", "Regina", "Winnipeg"});
        REGION_CITIES.put("Ontario", new String[]{"Toronto", "Ottawa", "Hamilton", "London"});
        REGION_CITIES.put("Quebec", new String[]{"Montreal", "Quebec City", "Laval", "Sherbrooke"});

        REGION_CITIES.put("North", new String[]{"Manaus", "Belem", "Boa Vista"});
        REGION_CITIES.put("Northeast", new String[]{"Recife", "Fortaleza", "Salvador"});
        REGION_CITIES.put("Southeast", new String[]{"Sao Paulo", "Rio de Janeiro", "Belo Horizonte"});
        REGION_CITIES.put("South", new String[]{"Curitiba", "Porto Alegre", "Florianopolis"});

        REGION_CITIES.put("Central", new String[]{"Mexico City", "Puebla", "Querétaro"});

        // Europe
        COUNTRY_AREA.put("UK", "Europe");
        COUNTRY_AREA.put("Germany", "Europe");
        COUNTRY_AREA.put("France", "Europe");
        COUNTRY_AREA.put("Italy", "Europe");
        COUNTRY_AREA.put("Spain", "Europe");

        COUNTRY_REGIONS.put("UK", new String[]{"England", "Scotland", "Wales"});
        COUNTRY_REGIONS.put("Germany", new String[]{"Bavaria", "Hesse", "Berlin", "NRW"});
        COUNTRY_REGIONS.put("France", new String[]{"Ile-de-France", "Provence", "Occitanie", "Auvergne"});
        COUNTRY_REGIONS.put("Italy", new String[]{"Lombardy", "Lazio", "Veneto", "Tuscany"});
        COUNTRY_REGIONS.put("Spain", new String[]{"Catalonia", "Madrid", "Andalusia", "Valencia"});

        REGION_CITIES.put("England", new String[]{"London", "Manchester", "Birmingham", "Leeds"});
        REGION_CITIES.put("Scotland", new String[]{"Edinburgh", "Glasgow", "Aberdeen"});
        REGION_CITIES.put("Wales", new String[]{"Cardiff", "Swansea", "Newport"});
        REGION_CITIES.put("Bavaria", new String[]{"Munich", "Nuremberg", "Augsburg"});
        REGION_CITIES.put("Hesse", new String[]{"Frankfurt", "Wiesbaden", "Darmstadt"});
        REGION_CITIES.put("Berlin", new String[]{"Berlin"});
        REGION_CITIES.put("NRW", new String[]{"Cologne", "Dusseldorf", "Dortmund"});
        REGION_CITIES.put("Ile-de-France", new String[]{"Paris", "Versailles"});
        REGION_CITIES.put("Provence", new String[]{"Marseille", "Nice"});
        REGION_CITIES.put("Occitanie", new String[]{"Toulouse", "Montpellier"});
        REGION_CITIES.put("Auvergne", new String[]{"Clermont-Ferrand"});
        REGION_CITIES.put("Lombardy", new String[]{"Milan", "Bergamo"});
        REGION_CITIES.put("Lazio", new String[]{"Rome"});
        REGION_CITIES.put("Veneto", new String[]{"Venice", "Verona"});
        REGION_CITIES.put("Tuscany", new String[]{"Florence", "Pisa"});
        REGION_CITIES.put("Catalonia", new String[]{"Barcelona"});
        REGION_CITIES.put("Madrid", new String[]{"Madrid"});
        REGION_CITIES.put("Andalusia", new String[]{"Seville", "Malaga"});
        REGION_CITIES.put("Valencia", new String[]{"Valencia"});

        // Asia
        COUNTRY_AREA.put("China", "Asia");
        COUNTRY_AREA.put("Japan", "Asia");
        COUNTRY_AREA.put("South Korea", "Asia");
        COUNTRY_AREA.put("India", "Asia");
        COUNTRY_AREA.put("Singapore", "Asia");

        COUNTRY_REGIONS.put("China", new String[]{"North", "East", "South", "West"});
        COUNTRY_REGIONS.put("Japan", new String[]{"Kanto", "Kansai", "Chubu"});
        COUNTRY_REGIONS.put("South Korea", new String[]{"Seoul", "Busan", "Daegu"});
        COUNTRY_REGIONS.put("India", new String[]{"North", "South", "West", "East"});
        COUNTRY_REGIONS.put("Singapore", new String[]{"Central"});

        REGION_CITIES.put("East", new String[]{"Shanghai", "Hangzhou", "Nanjing"});
        REGION_CITIES.put("North", new String[]{"Beijing", "Tianjin", "Shenyang"});
        REGION_CITIES.put("South", new String[]{"Guangzhou", "Shenzhen", "Xiamen"});
        REGION_CITIES.put("West", new String[]{"Chengdu", "Chongqing", "Xi'an"});
        REGION_CITIES.put("Kanto", new String[]{"Tokyo", "Yokohama"});
        REGION_CITIES.put("Kansai", new String[]{"Osaka", "Kyoto", "Kobe"});
        REGION_CITIES.put("Chubu", new String[]{"Nagoya"});
        REGION_CITIES.put("Seoul", new String[]{"Seoul"});
        REGION_CITIES.put("Busan", new String[]{"Busan"});
        REGION_CITIES.put("Daegu", new String[]{"Daegu"});
        REGION_CITIES.put("Central", new String[]{"Singapore"});

        // Africa & Oceania
        COUNTRY_AREA.put("South Africa", "Africa");
        COUNTRY_AREA.put("Egypt", "Africa");
        COUNTRY_AREA.put("Nigeria", "Africa");
        COUNTRY_AREA.put("Australia", "Oceania");
        COUNTRY_AREA.put("New Zealand", "Oceania");

        COUNTRY_REGIONS.put("South Africa", new String[]{"Gauteng", "Western Cape", "KwaZulu-Natal"});
        COUNTRY_REGIONS.put("Egypt", new String[]{"Cairo", "Alexandria"});
        COUNTRY_REGIONS.put("Nigeria", new String[]{"Lagos", "Abuja", "Kano"});
        COUNTRY_REGIONS.put("Australia", new String[]{"NSW", "Victoria", "Queensland"});
        COUNTRY_REGIONS.put("New Zealand", new String[]{"North Island", "South Island"});

        REGION_CITIES.put("Gauteng", new String[]{"Johannesburg", "Pretoria"});
        REGION_CITIES.put("Western Cape", new String[]{"Cape Town"});
        REGION_CITIES.put("KwaZulu-Natal", new String[]{"Durban"});
        REGION_CITIES.put("Cairo", new String[]{"Cairo"});
        REGION_CITIES.put("Alexandria", new String[]{"Alexandria"});
        REGION_CITIES.put("Lagos", new String[]{"Lagos"});
        REGION_CITIES.put("Abuja", new String[]{"Abuja"});
        REGION_CITIES.put("Kano", new String[]{"Kano"});
        REGION_CITIES.put("NSW", new String[]{"Sydney", "Newcastle"});
        REGION_CITIES.put("Victoria", new String[]{"Melbourne", "Geelong"});
        REGION_CITIES.put("Queensland", new String[]{"Brisbane", "Gold Coast"});
        REGION_CITIES.put("North Island", new String[]{"Auckland", "Wellington"});
        REGION_CITIES.put("South Island", new String[]{"Christchurch", "Dunedin"});
    }

    /** Default countries to populate the main dataset. */
    public static List<String> defaultCountries() {
        List<String> countries = new ArrayList<>();
        Collections.addAll(countries,
                // Americas
                "USA", "Canada", "Brazil", "Mexico",
                // Europe
                "UK", "Germany", "France", "Italy", "Spain",
                // Asia
                "China", "Japan", "South Korea", "India", "Singapore",
                // Africa & Oceania
                "South Africa", "Egypt", "Nigeria", "Australia", "New Zealand"
        );
        return countries;
    }

    /** Main dataset: one record per country with field ShipCountry. */
    public static JRDataSource buildMainCountriesDataSource(List<String> countries) {
        List<Map<String, ?>> rows = new ArrayList<>(countries.size());
        for (String c : countries) {
            Map<String, Object> m = new HashMap<>();
            m.put("ShipCountry", c);
            rows.add(m);
        }
        return new JRMapCollectionDataSource(rows);
    }

    /** Sub-datasets: synthetic shipments for each country totaling approx totalRecords. */
    public static Map<String, JRDataSource> buildSubDataSources(List<String> countries, int totalRecords) {
        // delegate to ranged variant (default last 5 years)
        return buildSubDataSources(countries, totalRecords, 2020, 2024);
    }

    /** Sub-datasets with explicit shipped date year range (inclusive). */
    public static Map<String, JRDataSource> buildSubDataSources(List<String> countries, int totalRecords, int startYear, int endYear) {
        Map<String, JRDataSource> map = new HashMap<>();
        if (totalRecords < countries.size()) {
            totalRecords = countries.size();
        }
        int basePerCountry = totalRecords / countries.size();
        int remainder = totalRecords % countries.size();

        Random rnd = new Random(42L);

        for (int idx = 0; idx < countries.size(); idx++) {
            String country = countries.get(idx);
            int count = basePerCountry + (idx < remainder ? 1 : 0);
            List<Map<String, ?>> rows = new ArrayList<>(count);

            String area = COUNTRY_AREA.getOrDefault(country, null);
            String[] regions = COUNTRY_REGIONS.getOrDefault(country, new String[]{"General"});

            for (int i = 0; i < count; i++) {
                String region = regions[rnd.nextInt(regions.length)];
                String[] cities = REGION_CITIES.getOrDefault(region, new String[]{region + " City"});
                String city = cities[rnd.nextInt(cities.length)];

                // Random shipped date within provided year range (inclusive)
                int span = Math.max(1, endYear - startYear + 1);
                int year = startYear + rnd.nextInt(span);
                int month = 1 + rnd.nextInt(12);
                int day = 1 + rnd.nextInt(28);
                int hour = rnd.nextInt(24);
                int minute = rnd.nextInt(60);
                LocalDateTime ldt = LocalDateTime.of(year, Month.of(month), day, hour, minute);
                Timestamp shipped = Timestamp.from(ldt.atZone(ZoneId.systemDefault()).toInstant());

                float freight = 10f + rnd.nextFloat() * 240f; // 10..250

                Map<String, Object> m = new HashMap<>();
                m.put("ShippedDate", shipped);
                m.put("Area", area);
                m.put("ShipRegion", region);
                m.put("ShipCity", city);
                m.put("Freight", freight);
                rows.add(m);
            }

            map.put(country, new JRMapCollectionDataSource(rows));
        }

        return map;
    }
}