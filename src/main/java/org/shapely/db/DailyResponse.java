package org.shapely.db;

import java.util.List;


public class DailyResponse {

    public String status;
    public Data data;

    public static class Data {
        public String subject;
        public List<DailyConstraint> constraints;
        public String seedKey;
        public String lang;
    }
}
