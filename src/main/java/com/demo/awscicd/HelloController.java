package com.demo.awscicd;


import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HelloController {

    @GetMapping("/hello")
    public Map<String, String> sayHello() {

        return Map.of(
            "message", "Hello from AWS CI/CD Pipeline!",
            "status", "Application is running"
        );
    }
}

