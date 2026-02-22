# `fusion-http`

## What is it?

`fusion-http` provides a Ring adapter for [FusionAuth's `java-http` server](https://github.com/FusionAuth/java-http) - a high performance, zero dependency HTTP server.
Performance is achieved by relying on Project Loom (Virtual Threads). That in turn greatly reduces complexity and the API of the whole project.

> `java-http` package is also planning an HTTP client, so when that lands, `fusion-http` might provide a `clj-http`-style wrapper for it too, maybe.

## Why?

Minimal footprint and zero dependencies make `fusion-http` a good target for creating APIs and servers in Clojure that can be compiled to native binaries using GraalVM's native-image.
Secondly, `fusion-http` is much smaller than Jetty and comes with less baggage because of that, resulting in better performance and easier integration.
Conversely, there are missing features worth mentioning:

- no websocket support - not a deal breaker for most, but YMMV
- only synchronous Ring handlers are supported - using virtual threads as the backbone mitigates the need for an async-style API. However, it also means that certain HTTP protocol features are not supported such as SSE (server-sent events) due to how the request lifecycle is handled in `java-http` - this will be an area of future explorations.
- unlike Jetty or other servers - there's no out-of-the-box support for Open Telemetry, [see this issue for details](https://github.com/FusionAuth/java-http/issues/34) 

# Features

- Ring-compliant adapter, just pass your handler and specify a port - just like the default Jetty adapter
- implements logging bridge for slf4j - this makes it play nicely with `clojure.tools.logging` when configured to use slf4j-compliant appender, [Mokujin 🪵](https://github.com/lukaszkorecki/mokujin) (+ `mokujin-logback`) etc
- zero-dependency Component


## Getting started

- add this project as dependency
- use the adapter:


```clojure
(def app
  (-> (fn [request]
        {:status 200
         :headers {"Content-Type" "application/json"}
         :body {:message "hello" }})

      (ring-json/wrap-json-body {:keywords? true})
      (ring-defaults/wrap-defaults ring-defaults/api-defaults)
      (ring-json/wrap-json-response)))

(def server
  (fusion-http.server/create app {:port 3000}))
```

### Configuration options

The second argument to `create` is a configuration map. All keys are optional except `:port` (which defaults to `3000`). Duration values accept either a number of seconds or a `java.time.Duration` instance.

| Key | Type | Description |
|-----|------|-------------|
| `:port` | `integer` | Port to listen on. Default: `3000` |
| `:context-path` | `string` | URI prefix the server handles |
| `:compress-by-default` | `boolean` | Whether responses are compressed when `Accept-Encoding` is present. Default: `true` |
| `:base-dir` | `string` | Base directory for the server |
| `:initial-read-timeout` | `number/Duration` | Timeout for the first byte read after socket accept. Default: `2s` |
| `:keep-alive-timeout` | `number/Duration` | Idle timeout between keep-alive requests. Default: `20s` |
| `:processing-timeout` | `number/Duration` | Timeout between request fully read and first response byte. Default: `10s` |
| `:shutdown-duration` | `number/Duration` | Max wait for worker threads during shutdown. Default: `10s` |
| `:request-buffer-size` | `integer` | Size of the request read buffer in bytes. Default: `16KB` |
| `:response-buffer-size` | `integer` | Size of the response buffer in bytes. Default: `64KB` |
| `:chunked-buffer-size` | `integer` | Buffer size for chunked transfer-encoding in bytes. Default: `4KB` |
| `:max-pending-socket-connections` | `integer` | Max queued socket connections per listener. Default: `250` |
| `:max-request-body-size` | `map` | Map of `Content-Type` → max bytes (e.g. `{"*" 134217728}`). Default: `128MB` for `*`, `10MB` for `application/x-www-form-urlencoded` |
| `:max-request-header-size` | `integer` | Max HTTP request header size in bytes. Default: `128KB` |
| `:max-requests-per-connection` | `integer` | Max requests on a single persistent connection. Default: `100000` |
| `:max-response-chunk-size` | `integer` | Max chunk size in response in bytes. Default: `16KB` |
| `:max-bytes-to-drain` | `integer` | Max bytes to drain from unread request body on keep-alive. Default: `256KB` |
| `:minimum-read-throughput` | `long` | Min client read speed in bytes/sec (`-1` to disable). Default: `16KB/s` |
| `:minimum-write-throughput` | `long` | Min client write speed in bytes/sec (`-1` to disable). Default: `16KB/s` |
| `:read-throughput-calculation-delay` | `number/Duration` | Delay before enforcing min read throughput. Default: `5s` |
| `:write-throughput-calculation-delay` | `number/Duration` | Delay before enforcing min write throughput. Default: `5s` |

See the [HTTPServerConfiguration reference](https://github.com/FusionAuth/java-http/blob/main/src/main/java/io/fusionauth/http/server/HTTPServerConfiguration.java) for more details on each option.

To stop the server, invoke `.close` on the instance. Because `HTTPServer` class implements `AutoCloseable`, `with-open` will also work. The server will not block the main thread so it's best to use it with Component or something similar. 

You can also use `fusion-http.server.component` namespace to create a Component - which provides automatic dependency injection. See tests for details.

## Progress

- [x] make it work with a CRUD API implemented using typical Ring stack (core, middlewares, defaults, Ring-compat router and JSON based comms)
- [x] verify it works over HTTP
- [ ] finalize naming
- [ ] more docs, doc strings, examples
