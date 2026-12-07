package il.soulSalttrader.shabbattimes.remote.backend.connectivity

enum class BackendConnectionStatus {
    /** The device has no validated internet access. The server is not even probed. */
    NoInternet,

    /** The device is online, but our server did not answer its health check (e.g. turned off). */
    BackendUnreachable,

    /** The device is online and our server answered its health check. */
    Connected,
}
