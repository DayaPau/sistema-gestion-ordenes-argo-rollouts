
package com.dayana.calidad.orders.app;

import com.dayana.calidad.orders.repository.InMemoryOrderRepository;
import com.dayana.calidad.orders.service.OrderService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * HTTP entry point for progressive delivery.
 */
public final class OrderHttpServer {

  private static final String VERSION = "v3-faulty";;
  private static final int PORT = 8080;

  private OrderHttpServer() {
  }

  public static void main(final String[] args) throws IOException {

    final OrderService orderService =
        new OrderService(new InMemoryOrderRepository());

    orderService.registerOrder("Alice", "Laptop");
    orderService.registerOrder("Bob", "Phone");

    final HttpServer server =
        HttpServer.create(new InetSocketAddress(PORT), 0);

    server.createContext("/", exchange ->
        respond(exchange, 200, "text/html", renderPage(orderService)));

    server.createContext("/version", exchange ->
        respond(exchange, 200, "text/plain", VERSION));

    server.createContext("/health", exchange ->
        respond(exchange, 200, "text/plain", "OK"));

    server.createContext("/orders", exchange ->
        respond(exchange, 500, "text/plain", 
          "ERROR: Order processing service unavailable"));

    server.start();

    System.out.println("Order Management System " + VERSION);
    System.out.println("Server running on port " + PORT);
  }

  private static String getOrders(final OrderService service) {

    final ByteArrayOutputStream output =
        new ByteArrayOutputStream();

    try (PrintStream printer = new PrintStream(
        output, true, StandardCharsets.UTF_8)) {

      new OrderPrinter(printer)
          .printOrders(service.getRegisteredOrders());
    }

    return output.toString(StandardCharsets.UTF_8);
  }

  private static String renderPage(final OrderService service) {

    final String orders = getOrders(service)
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;");

    return """
        <!DOCTYPE html>
        <html lang="es">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport"
                content="width=device-width, initial-scale=1">
          <title>Sistema de Gestion de Ordenes</title>
          <style>
            body {
              font-family: Arial, sans-serif;
              background: #f1f5f9;
              margin: 0;
              color: #1e293b;
            }
            header {
              background: #b91c1c;
              color: white;
              padding: 30px;
            }
            main {
              max-width: 850px;
              margin: 30px auto;
              padding: 25px;
              background: white;
              border-radius: 12px;
            }
            pre {
              white-space: pre-wrap;
              background: #f8fafc;
              padding: 20px;
              border-radius: 8px;
            }
            .status {
              color: #15803d;
              font-weight: bold;
            }
            .metric {
              background: #ecfdf5;
              border: 1px solid #a7f3d0;
              border-radius: 10px;
              padding: 20px;
              margin: 20px 0;
            }
            .metric strong {
              display: block;
              font-size: 36px;
              color: #047857;
              margin-top: 8px;
            }
          </style>
        </head>
        <body>
          <header>
            <h1>Sistema de Gestion de Ordenes</h1>
            <h2>Version 3.0 - Faulty Release</h2>
          </header>
          <main>
            <p class="status">Servicio operativo</p>

            <div class="metric">
              <span>Total de ordenes registradas</span>
              <strong>%d</strong>
            </div>

            <h2>Ordenes registradas</h2>
            <pre>%s</pre>

            <p>Procesos de Software - Argo Rollouts</p>
          </main>
        </body>
        </html>
        """.formatted(
            service.getRegisteredOrders().size(),
            orders);
  }

  private static void respond(
      final HttpExchange exchange,
      final int status,
      final String contentType,
      final String response) throws IOException {

    final byte[] bytes =
        response.getBytes(StandardCharsets.UTF_8);

    exchange.getResponseHeaders().set(
        "Content-Type", contentType + "; charset=UTF-8");

    exchange.getResponseHeaders().set(
        "X-App-Version", VERSION);

    exchange.sendResponseHeaders(status, bytes.length);

    try (var body = exchange.getResponseBody()) {
      body.write(bytes);
    }
  }
}
