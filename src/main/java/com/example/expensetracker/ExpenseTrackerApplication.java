package com.example.expensetracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication  // it contains three annotations: @SpringBootConfiguration, @EnableAutoConfiguration, @ComponentScan
public class ExpenseTrackerApplication {

    public static void main(String[] args) {

        SpringApplication.run(          //it handles creation and initialization of application context . It acts as an IoC container
            ExpenseTrackerApplication.class, args
        );
    }
}