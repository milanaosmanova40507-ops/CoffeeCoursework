package ru.coursework.server;

import com.caucho.hessian.server.HessianSkeleton;
import com.sun.net.httpserver.HttpServer;

import java.io.OutputStream;
import java.net.InetSocketAddress;

public class ServerApp {
    public static void main(String[] args) throws Exception {
        CoffeeService service = new CoffeeServiceImpl();
        HessianSkeleton skeleton = new HessianSkeleton(service, CoffeeService.class);

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/coffee", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            exchange.getResponseHeaders().add("Content-Type", "application/x-hessian");
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream os = exchange.getResponseBody()) {
                try {
                    skeleton.invoke(exchange.getRequestBody(), os);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });

        server.start();
        System.out.println("СЕРВЕР ЗАПУЩЕН: http://localhost:8080/coffee");
    }
}