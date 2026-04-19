package com.sar.web.handler;

import com.sar.web.http.Request;
import com.sar.web.http.Response;
import com.sar.web.http.ReplyCode;

public abstract class AbstractRequestHandler {
    protected static final String DEFAULT_MIME_TYPE = "application/octet-stream";
    
    // Template method pattern
    public void handle(Request request, Response response, java.io.OutputStream out) {
        // Pre-processing
        preHandle(request, response);
        
        // Handle request based on HTTP method
        switch (request.method.toUpperCase()) {
            case "GET":
                handleGet(request, response, out);
                break;
            case "POST":
                handlePost(request, response, out);
                break;
            case "DELETE":
                handleDelete(request, response, out);
                break;
            default:
                handleUnsupportedMethod(request, response);
        }
        
        // Post-processing
        postHandle(request, response);
    }

    protected void preHandle(Request request, Response response) {
        // Default pre-processing, can be overridden
    }

    protected void postHandle(Request request, Response response) {
        // Default post-processing, can be overridden
    }

    protected abstract void handleGet(Request request, Response response, java.io.OutputStream out);
    protected abstract void handlePost(Request request, Response response, java.io.OutputStream out);
    
    protected void handleDelete(Request request, Response response, java.io.OutputStream out) {
        handleUnsupportedMethod(request, response);
    }
    
    protected void handleUnsupportedMethod(Request request, Response response) {
        response.setError(ReplyCode.NOTIMPLEMENTED, request.version);
    }
}