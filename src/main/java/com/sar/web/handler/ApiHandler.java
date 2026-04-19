package com.sar.web.handler;

import com.sar.service.GroupService;
import com.sar.web.http.Request;
import com.sar.web.http.Response;
import com.sar.web.http.ReplyCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ApiHandler provides RESTful JSON API for group management.
 * 
 * This handler returns JSON responses, not HTML pages.
 * The index.html page uses JavaScript to call these endpoints via AJAX.
 * 
 * Endpoints:
 * - GET /api → Returns JSON array of all groups
 * - POST /api → Creates/updates a group, returns JSON response
 * 
 * Response format should be JSON with appropriate HTTP headers.
 */
public class ApiHandler extends AbstractRequestHandler {
    private static final Logger logger = LoggerFactory.getLogger(ApiHandler.class);
    private final GroupService groupService;

    public ApiHandler(GroupService groupService) {
        this.groupService = groupService;
    }

    /**
     * Handles GET /api - Returns all groups as JSON.
     * 
     * The response should contain group data in JSON format that the
     * JavaScript in index.html can parse and display in the table.
     * 
     * Appropriate HTTP headers must be set for JSON responses.
     */
@Override
    protected void handleGet(Request request, Response response, java.io.OutputStream out) {
        logger.debug("GET /api - Fetching all groups");
        try {
            String htmlTable = groupService.generateGroupHtml();
            
            // Calculamos o tamanho exato da tabela no formato que o servidor usa
            byte[] tableBytes = htmlTable.getBytes("ISO-8859-1");
            
            // 1. Definimos o tipo de texto e o tamanho exato (Content-Length)
            response.setHeader("Content-Type", "text/html; charset=ISO-8859-1");
            response.setHeader("Content-Length", String.valueOf(tableBytes.length));
            
            // 2. Enviamos a resposta normal
            response.setCode(ReplyCode.OK);
            response.setText(htmlTable);
            
        } catch (Exception e) {
            logger.error("Error fetching groups", e);
            response.setCode(ReplyCode.BADREQ);
            response.setText("<p>Internal Server Error</p>");
        }
    }


    /**
     * Handles POST /api - Create or update a group.
     * 
     * The form data from index.html contains group information that
     * should be validated and persisted using the GroupService.
     * 
     * Response should be JSON indicating success or failure.
     * Appropriate HTTP headers must be set.
     */
    @Override
    protected void handlePost(Request request, Response response, java.io.OutputStream out) {
        logger.debug("POST /api - Creating/updating group");
        
        try {
            // 1. Extrair o groupNumber do Request.postParameters
            String groupNumber = request.getPostParameters().getProperty("groupNumber");
            
            // 2. Validar se o groupNumber não está vazio
            if (groupNumber == null || groupNumber.trim().isEmpty()) {
                String errorJson = "{\"error\": \"groupNumber is required and cannot be empty\"}";
                response.setHeader("Content-Type", "application/json");
                response.setHeader("Content-Length", String.valueOf(errorJson.getBytes().length));
                response.setCode(ReplyCode.BADREQ); // HTTP 400
                response.setText(errorJson);
                return;
            }
            
            // 3. Extrair os números e nomes
            String number0 = request.getPostParameters().getProperty("number0", "");
            String number1 = request.getPostParameters().getProperty("number1", "");
            String name0 = request.getPostParameters().getProperty("name0", "");
            String name1 = request.getPostParameters().getProperty("name1", "");
            
            String[] numbers = { number0, number1 };
            String[] names = { name0, name1 };
            
            // 4. Extrair o counter (se for 'on', é true, senão false)
            String counterParam = request.getPostParameters().getProperty("counter");
            boolean counter = "on".equalsIgnoreCase(counterParam);
            
            // 5. Chamar o serviço para gravar o grupo
            groupService.saveGroup(groupNumber, numbers, names, counter);
            
            // 6. Definir o cookie
            response.setHeader("Set-Cookie", "lastGroupNumber=" + groupNumber + "; Path=/");
            
            // 7. Definir a resposta de sucesso com JSON
            String successJson = "{\"success\": true, \"message\": \"Group saved successfully\"}";
            response.setHeader("Content-Type", "application/json");
            response.setHeader("Content-Length", String.valueOf(successJson.getBytes().length));
            response.setCode(ReplyCode.OK);
            response.setText(successJson);
            
        } catch (Exception e) {
            logger.error("Error processing POST request", e);
            String errorJson = "{\"error\": \"Internal server error\"}";
            response.setHeader("Content-Type", "application/json");
            response.setHeader("Content-Length", String.valueOf(errorJson.getBytes().length));
            response.setCode(ReplyCode.BADREQ);
            response.setText(errorJson);
        }
    }

    @Override
    protected void handleDelete(Request request, Response response, java.io.OutputStream out) {
        logger.debug("DELETE /api - Deleting group");
        try {
            // O frontend manda o parâmetro pelo URL, ex: /api?groupNumber=1
            String query = request.urlText;
            String groupNumber = null;
            
            // Extrair o número do grupo da string "?groupNumber=1"
            if (query != null && query.contains("groupNumber=")) {
                groupNumber = query.substring(query.indexOf("groupNumber=") + 12);
            }
            
            if (groupNumber == null || groupNumber.trim().isEmpty()) {
                response.setCode(ReplyCode.BADREQ);
                response.setText("{\"error\": \"Group number is required\"}");
                return;
            }
            
            // Chama o serviço para apagar na base de dados
            groupService.deleteGroup(groupNumber);
            
            // Sucesso!
            response.setCode(ReplyCode.OK);
            response.setHeader("Content-Type", "application/json");
            response.setText("{\"success\": true}");
            
        } catch (Exception e) {
            logger.error("Error deleting group", e);
            response.setCode(ReplyCode.BADREQ);
            response.setText("{\"error\": \"Failed to delete group\"}");
        }
    }
}