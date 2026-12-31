# ziti-springboot4

Hosts a Spring Boot 4 web application on a [Ziti service](https://openziti.io), without opening a port. It is the counterpart of
`ziti-springboot`, which needs Spring Boot 3: Tomcat 11 no longer has the class that one extends.

Add the dependency and two properties. No change to the application is needed:

```properties
ziti.id = <path to ziti identity file>
ziti.service-name = <ziti service to host>
```

- `server.port` and `server.address` have no effect. If the service cannot be hosted, the application does not start; it never falls back to a port.
- `server.tomcat.accept-count` is the number of connections that may wait until they are accepted.
- `HttpServletRequest.getRemoteAddr()` is the name of the calling identity.
- Define a bean of the type `ZitiContext` to use one that you created yourself.
- The network is only contacted when the web server starts, so tests with a mock web environment do not need it.
- Without `ziti.service-name` nothing changes.
- Servlet applications with the embedded Tomcat only.
