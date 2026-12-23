package app.jumpjump.extension;

@SuppressWarnings("unused")
public final class ResponseRewriter {

    private static final String[][] REPLACEMENTS = {
            {"\\\"adConfig\\\"", "\\\"adConfigX\\\""},
            {"\\\"appVersionNew\\\"", "\\\"appVersionNewX\\\""},
            {"\\\"announcement\\\"", "\\\"announcementX\\\""},
            {"\\\"announcements\\\"", "\\\"announcementsX\\\""},
            {"\\\"proxyRunTime\\\":5400", "\\\"proxyRunTime\\\":8640000"},
            {"\\\"subscibe\\\":{\\\"visible\\\":true", "\\\"subscibe\\\":{\\\"visible\\\":false"},
            {"\\\"invite\\\":{\\\"visible\\\":true", "\\\"invite\\\":{\\\"visible\\\":false"},
            {"\\\"memberLevel\\\":0,\\\"showServiceExpireTime\\\"", "\\\"memberLevel\\\":2,\\\"showServiceExpireTime\\\""},
            {"\\\"split\\\":{\\\"visible\\\":true,\\\"available\\\":false", "\\\"split\\\":{\\\"visible\\\":true,\\\"available\\\":true"},
            {"\\\"adWaitTime\\\":2", "\\\"adWaitTime\\\":0"},
            {"\\\"checkAppToken\\\":true", "\\\"checkAppToken\\\":false"},
            {"\\\"trafficConfig\\\":{\\\"enable\\\":true", "\\\"trafficConfig\\\":{\\\"enable\\\":false"},
    };

    private ResponseRewriter() {
    }

    public static String rewrite(String raw) {
        if (raw == null) {
            return null;
        }
        String out = raw;
        for (String[] pair : REPLACEMENTS) {
            out = out.replace(pair[0], pair[1]);
        }
        return out;
    }
}
