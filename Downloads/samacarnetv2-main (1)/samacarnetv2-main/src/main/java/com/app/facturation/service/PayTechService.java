package com.app.facturation.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@Service
public class PayTechService {

    private final String API_KEY = "c27c6cbbb3e53801d19c5fc9daf4f6d64a6d8084128a99414cd37e773dffc37d";
    private final String API_SECRET = "c0ffb1bdd99b830b73c59fc973b28ba8b2aade9fbc76a520d08e12fd533320b7";
    private final String REQUEST_PAYMENT_URL = "https://paytech.sn/api/payment/request-payment";

    // CHANGEZ CE DOMAINE par votre domaine en production (sans / à la fin), ex:
    // https://mon-site.com
    private final String DOMAIN_URL = "https://slobbery-skydiver-pregame.ngrok-free.dev";

    public String createPaymentUrl(Long userId, int invoiceCount) {
        int price = 0;
        String name = "";
        if (invoiceCount == 25) {
            price = 1500;
            name = "Carnet Basique - 25 Factures";
        } else if (invoiceCount == 50) {
            price = 2500;
            name = "Carnet Pro - 50 Factures";
        } else if (invoiceCount == 150) {
            price = 6000;
            name = "Carnet Expert - 150 Factures";
        } else {
            throw new IllegalArgumentException("Montant de carnet inconnu");
        }

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Accept", "application/json");
        headers.set("API_KEY", API_KEY);
        headers.set("API_SECRET", API_SECRET);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("item_name", name);
        body.add("item_price", String.valueOf(price));
        body.add("currency", "XOF");
        body.add("ref_command", UUID.randomUUID().toString());
        body.add("command_name", "Achat Carnet de Factures");
        body.add("env", "test"); // Mettre "prod" quand on passe en production
        body.add("ipn_url", DOMAIN_URL + "/api/payment/ipn");
        body.add("success_url", DOMAIN_URL + "/api/payment/success");
        body.add("cancel_url", DOMAIN_URL + "/carnets");
        body.add("custom_field", userId + "_" + invoiceCount);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(REQUEST_PAYMENT_URL, request, String.class);
            if (response.getBody() != null) {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                Map<String, Object> map = mapper.readValue(response.getBody(), Map.class);

                if ("1".equals(String.valueOf(map.get("success")))) {
                    return (String) map.get("redirect_url");
                } else {
                    System.err.println("Réponse d'erreur PayTech : " + response.getBody());
                    throw new RuntimeException("Erreur API PayTech : " + response.getBody());
                }
            }
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            System.err.println("Erreur HTTP PayTech : " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
            throw new RuntimeException(
                    "Erreur au niveau de PayTech : " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
        } catch (Exception e) {
            System.err.println("Erreur générale PayTech: " + e.getMessage());
            throw new RuntimeException("Problème de connexion avec PayTech : " + e.getMessage());
        }
        return null;
    }
}
