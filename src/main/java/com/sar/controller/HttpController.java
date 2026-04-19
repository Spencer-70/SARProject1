package com.sar.controller;

import com.sar.web.handler.AbstractRequestHandler;
import com.sar.web.handler.ApiHandler;
import com.sar.web.handler.EventHandler;
import com.sar.web.handler.StaticFileHandler;
import com.sar.web.http.Request;
import com.sar.web.http.Response;
import com.sar.web.http.ReplyCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * HttpController routes incoming HTTP requests to the appropriate handlers.
 * 
 * Routing Strategy:
 * The controller maintains a map of endpoint names to handler instances.
 * When a request arrives, it extracts the endpoint from the URL and matches it
 * against registered handlers. If no match is found, it falls back to the
 * StaticFileHandler to serve static content.
 * 
 * Handler Registration:
 * Handlers are registered during initialization in Main.java via dependency injection.
 * Each handler extends AbstractRequestHandler and implements specific request logic.
 * 
 * Examples:
 * - /api or /sarAPI → ApiHandler
 * - /events → EventHandler (for SSE)
 * - /index.html → StaticFileHandler (default)
 */
public class HttpController {
    private static final Logger logger = LoggerFactory.getLogger(HttpController.class);
    
    private final Map<String, AbstractRequestHandler> handlers;
    private final StaticFileHandler defaultHandler;

    public HttpController(ApiHandler apiHandler, EventHandler eventHandler, StaticFileHandler staticFileHandler) {
        this.handlers = new HashMap<>();
        this.defaultHandler = staticFileHandler;
        
        // Register handlers for different endpoints
        // Each handler is responsible for a specific URL pattern or functionality
        registerHandler("api", apiHandler);
        registerHandler("events", eventHandler);
    }

    /**
     * Registers a handler for a specific endpoint
     */
    public void registerHandler(String endpoint, AbstractRequestHandler handler) {
        handlers.put(endpoint.toLowerCase(), handler);
        logger.info("Registered handler for endpoint: {}", endpoint);
    }

    /**
     * Routes and handles the request
     */
    public void handleRequest(Request request, Response response, java.io.OutputStream out) {
        try {
            //Check if request is null
            if (request == null) {
                response.setError(ReplyCode.BADREQ,"HTTP/1.1");
                return;
            }
            // Normalize URL
            String url = request.urlText.toLowerCase();
            
            // Remove a query string (tudo a partir do '?') para o routing funcionar corretamente
            int questionMarkIndex = url.indexOf('?');
            if (questionMarkIndex != -1) {
                url = url.substring(0, questionMarkIndex);
            }
            //adicionei por causa do delete (http://localhost:20000/api?groupNumber=42) a seguir ao api 
            //são dados, para ir para o ApiHandler tem de acabar em api, o resto é dados
            //Métodos como o DELETE ou o GET não têm um Body no protocolo HTTP 
            //têm de escrever a mensagem toda no próprio endereço do destinatário URL
            //Daí ficar: /api?groupNumber=42

            while (url.startsWith("/")) {
                url = url.substring(1);
            }

            // Find appropriate handler
            AbstractRequestHandler handler = null;
            for (Map.Entry<String, AbstractRequestHandler> entry : handlers.entrySet()) {
                if (url.endsWith(entry.getKey())) {
                    handler = entry.getValue();
                    break;
                }
            }

            // Use default handler if no specific handler found
            if (handler == null) {
                handler = defaultHandler;
            }

            // Handle the request
            logger.info("Routing request to handler: {}", handler.getClass().getSimpleName());
            handler.handle(request, response, out);

        } catch (Exception e) {
            logger.error("Error handling request", e);
            response.setError(ReplyCode.NOTIMPLEMENTED, request.version);
        }
    }
}