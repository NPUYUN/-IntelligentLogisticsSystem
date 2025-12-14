package com.software.logistic.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
public class CommonController {

    @GetMapping(value = "/pcas.json", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getPcasJson() {
        try {
            ClassPathResource resource = new ClassPathResource("pcas.json");
            String json = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            return ResponseEntity.ok(json);
        } catch (IOException e) {
            return ResponseEntity.status(500).body("{\"code\":500,\"message\":\"pcas.json加载失败\"}");
        }
    }
}
