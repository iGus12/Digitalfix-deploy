package com.digitalfix.bff.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

@Configuration
public class ProxyHeaderSanitizerConfig {

    public ProxyHeaderSanitizerConfig(List<RestTemplate> restTemplates) {
        ClientHttpRequestInterceptor interceptor = (request, body, execution) -> {
            ClientHttpResponse response = execution.execute(request, body);
            HttpHeaders cleanHeaders = new HttpHeaders();
            cleanHeaders.putAll(response.getHeaders());
            cleanHeaders.remove(HttpHeaders.TRANSFER_ENCODING);
            cleanHeaders.remove(HttpHeaders.CONNECTION);

            return new ClientHttpResponse() {
                @Override
                public HttpStatusCode getStatusCode() throws IOException {
                    return response.getStatusCode();
                }

                @Override
                public String getStatusText() throws IOException {
                    return response.getStatusText();
                }

                @Override
                public void close() {
                    response.close();
                }

                @Override
                public InputStream getBody() throws IOException {
                    return response.getBody();
                }

                @Override
                public HttpHeaders getHeaders() {
                    return cleanHeaders;
                }
            };
        };

        for (RestTemplate rt : restTemplates) {
            rt.getInterceptors().add(interceptor);
        }
    }
}
