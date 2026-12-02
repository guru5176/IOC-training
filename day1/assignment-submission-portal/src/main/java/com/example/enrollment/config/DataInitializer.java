package com.example.enrollment.config;

import com.example.enrollment.model.Course;
import com.example.enrollment.model.Role;
import com.example.enrollment.model.User;
import com.example.enrollment.repository.CourseRepository;
import com.example.enrollment.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String studentPassword;

    public DataInitializer(UserRepository userRepository,
                           CourseRepository courseRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.seed.admin-password}") String adminPassword,
                           @Value("${app.seed.student-password}") String studentPassword) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.studentPassword = studentPassword;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("admin")) {
            userRepository.save(new User(
                    "admin",
                    passwordEncoder.encode(adminPassword),
                    "System Administrator",
                    Role.ROLE_ADMIN
            ));
        }

        if (!userRepository.existsByUsername("student")) {
            userRepository.save(new User(
                    "student",
                    passwordEncoder.encode(studentPassword),
                    "Demo Student",
                    Role.ROLE_STUDENT
            ));
        }

        if (courseRepository.count() == 0) {
            courseRepository.saveAll(List.of(
                    new Course("CS101", "Introduction to Programming", "Dr. Alan Turing", 100, 30),
                    new Course("DSA-A2", "Data Structures Report", "Dr. Grace Hopper", 100, 30),
                    new Course("DB-A3", "Database Design Project", "Prof. Edgar Codd", 150, 30),
                    new Course("WEB-A4", "Responsive Web Portfolio", "Prof. Tim Berners-Lee", 200, 30)
            ));
        }
    }
}
