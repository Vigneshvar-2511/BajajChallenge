package com.example.webhook_solution;

import com.example.webhook_solution.dto.SolutionRequest;
import com.example.webhook_solution.dto.WebhookRequest;
import com.example.webhook_solution.dto.WebhookResponse;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ApiRunner implements ApplicationRunner {

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public void run(ApplicationArguments args) throws Exception {
        System.out.println("application started, running the api flow...");

        // generate the webhook
        WebhookResponse webhookResponse = generateWebhook();

        if (webhookResponse != null && webhookResponse.getWebhook() != null) {
            System.out.println("successfully generated webhook: " + webhookResponse.getWebhook());
            System.out.println("access token received");

            // solve the sql problem and get the query
            String sqlQuery = getSqlQuery();

            // submit the solution
            submitSolution(webhookResponse.getWebhook(), webhookResponse.getAccessToken(), sqlQuery);
        } else {
            System.err.println("failed to generate webhook");
        }
    }

    private WebhookResponse generateWebhook() {
        String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

        WebhookRequest requestPayload = new WebhookRequest();
        requestPayload.setName("Vigneshvar Thongala");
        requestPayload.setRegNo("22BAI1052");
        requestPayload.setEmail("vigneshvar.2022@vitstudent.ac.in");

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<WebhookRequest> entity = new HttpEntity<>(requestPayload, headers);

        try {
            return restTemplate.postForObject(url, entity, WebhookResponse.class);
        } catch (Exception e) {
            System.err.println("error calling generateWebhook api: " + e.getMessage());
            return null;
        }
    }

    private String getSqlQuery() {
        return "WITH EmployeeAges AS (" +
                "    SELECT EMP_ID, FIRST_NAME, LAST_NAME, DEPARTMENT AS DEPARTMENT_ID, DOB " +
                "    FROM EMPLOYEE" +
                ") " +
                "SELECT e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME, " +
                "       (SELECT COUNT(*) FROM EmployeeAges e2 " +
                "        WHERE e2.DEPARTMENT_ID = e1.DEPARTMENT_ID AND e2.DOB > e1.DOB) AS YOUNGER_EMPLOYEES_COUNT " +
                "FROM EmployeeAges e1 " +
                "JOIN DEPARTMENT d ON e1.DEPARTMENT_ID = d.DEPARTMENT_ID " +
                "ORDER BY e1.EMP_ID DESC";
    }

    private void submitSolution(String webhookUrl, String accessToken, String finalQuery) {
        // fallback if webhook is blank
        String url = (webhookUrl != null && !webhookUrl.isBlank())
                ? webhookUrl
                : "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";

        SolutionRequest solutionPayload = new SolutionRequest();
        solutionPayload.setFinalQuery(finalQuery);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // depending on api requirement, either raw token or Bearer prefix
        headers.set("Authorization", accessToken);

        HttpEntity<SolutionRequest> entity = new HttpEntity<>(solutionPayload, headers);

        try {
            ResponseEntity<String> response =
                    restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
            System.out.println("successfully submitted the solution! status: " + response.getStatusCode());
            System.out.println("response body: " + response.getBody());
        } catch (Exception e) {
            System.err.println("error submitting the solution: " + e.getMessage());
        }
    }
}
