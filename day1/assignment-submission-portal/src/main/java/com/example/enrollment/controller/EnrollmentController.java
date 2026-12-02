package com.example.enrollment.controller;

import com.example.enrollment.model.User;
import com.example.enrollment.service.EnrollmentService;
import com.example.enrollment.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final UserService userService;

    public EnrollmentController(EnrollmentService enrollmentService, UserService userService) {
        this.enrollmentService = enrollmentService;
        this.userService = userService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User currentUser = userService.findByUsername(userDetails.getUsername());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("courses", enrollmentService.getCourseSummaries(currentUser));
        model.addAttribute("myEnrollments", enrollmentService.getStudentEnrollments(currentUser));
        return "dashboard";
    }

    @GetMapping({"/courses", "/assignments"})
    public String courses(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User currentUser = userService.findByUsername(userDetails.getUsername());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("courses", enrollmentService.getCourseSummaries(currentUser));
        return "courses";
    }

    @GetMapping({"/enrollments/my", "/submissions/my"})
    public String myEnrollments(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        User currentUser = userService.findByUsername(userDetails.getUsername());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("enrollments", enrollmentService.getStudentEnrollments(currentUser));
        return "my-enrollments";
    }

    @PostMapping({"/enrollments/enroll/{courseId}", "/submissions/submit/{courseId}"})
    public String enroll(@PathVariable Long courseId,
                         @AuthenticationPrincipal UserDetails userDetails,
                         RedirectAttributes redirectAttributes) {
        User currentUser = userService.findByUsername(userDetails.getUsername());
        try {
            enrollmentService.enrollStudent(currentUser, courseId);
            redirectAttributes.addFlashAttribute("successMessage", "Assignment submitted successfully!");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/assignments";
    }

    @PostMapping({"/enrollments/drop/{enrollmentId}", "/submissions/{enrollmentId}/withdraw"})
    public String drop(@PathVariable Long enrollmentId,
                       @AuthenticationPrincipal UserDetails userDetails,
                       RedirectAttributes redirectAttributes) {
        User currentUser = userService.findByUsername(userDetails.getUsername());
        try {
            enrollmentService.dropEnrollment(currentUser, enrollmentId);
            redirectAttributes.addFlashAttribute("successMessage", "Submission withdrawn.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/submissions/my";
    }
}
