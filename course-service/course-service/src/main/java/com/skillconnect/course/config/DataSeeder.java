package com.skillconnect.course.config;

import com.skillconnect.course.model.Course;
import com.skillconnect.course.model.CourseStatus;
import com.skillconnect.course.repository.CourseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Inserts a few sample courses when the table is empty, so the UI has data from day one. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final CourseRepository repository;

    public DataSeeder(CourseRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        CourseStatus published = CourseStatus.PUBLISHED;
        repository.saveAll(List.of(
                new Course("Java Fundamentals", "Core Java, OOP, collections and exceptions.",
                        "Backend", "6 weeks", "Anita Rao", BigDecimal.ZERO, published),
                new Course("Spring Boot Microservices", "REST APIs, JPA, JWT security and service communication.",
                        "Backend", "8 weeks", "Rahul Mehta", new BigDecimal("1499.00"), published),
                new Course("React for Beginners", "Components, props, state, hooks and React Router.",
                        "Frontend", "5 weeks", "Sneha Iyer", new BigDecimal("999.00"), published),
                new Course("SQL and Database Design", "Relational modelling, joins and indexing.",
                        "Database", "4 weeks", "Karan Shah", new BigDecimal("799.00"), published),
                new Course("Git and GitHub Essentials", "Branching, pull requests and team workflows.",
                        "Tools", "2 weeks", "Anita Rao", BigDecimal.ZERO, published)));
    }
}