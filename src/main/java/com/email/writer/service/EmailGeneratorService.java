package com.email.writer.service;

import com.email.writer.app.EmailRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Service
public class EmailGeneratorService {

    private final WebClient webClient;

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    public EmailGeneratorService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }


    public String generateEmailReply(EmailRequest emailRequest) {
        // 1. build prompt

        String prompt = buildPrompt(emailRequest);

        // 2. craft a request
        // this is the request format ( key -value pair
         /* {  "contents": [
            {
               "parts": [  { "text": "what is gemini ?"  } ]
             } ]
         }*/

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );


        // 3. do req and get response
        // for api call we use web client (web flux)

        String response = webClient.post()
                .uri(geminiApiUrl + geminiApiKey)
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        // 4. extract response and return
        return extractResponseContent(response);


    }

    private String extractResponseContent(String response) {

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode rootNode = objectMapper.readTree(response);
            return rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

        } catch (Exception e){
            return "Error processing request" + e.getMessage() ;
        }

    }

    private String buildPrompt(EmailRequest emailRequest) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Generate a professional email reply for the following email content. Please don't generate any subject line.");

        if(emailRequest.getTone() != null && !emailRequest.getTone().isEmpty()) {
            prompt.append(" The tone of the email should be ").append(emailRequest.getTone()).append(".");
        }

        prompt.append("\n Original email: \n").append(emailRequest.getEmailContent());

        return prompt.toString();


    }



}
