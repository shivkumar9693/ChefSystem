package com.chefsystem.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/customer")
public class CustomerSuspendedController {

    @GetMapping("/suspended")
    public String suspended() {
        return "customer/suspended";
    }
}
