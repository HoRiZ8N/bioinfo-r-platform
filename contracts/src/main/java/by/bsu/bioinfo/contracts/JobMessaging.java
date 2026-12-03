package by.bsu.bioinfo.contracts;

public final class JobMessaging {

    public static final String EXCHANGE = "bioinfo.jobs";
    public static final String REQUEST_QUEUE = "bioinfo.jobs.requests";
    public static final String STATUS_QUEUE = "bioinfo.jobs.status";
    public static final String REQUEST_ROUTING_KEY = "job.requested";
    public static final String STATUS_ROUTING_KEY = "job.status";

    private JobMessaging() {
    }
}
