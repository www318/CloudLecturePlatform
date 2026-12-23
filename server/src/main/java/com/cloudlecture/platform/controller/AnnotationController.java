package com.cloudlecture.platform.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/annotations")
public class AnnotationController {

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER', 'ADMIN')")
    public ResponseEntity<?> deleteAnnotation(@PathVariable Long id) {
        return ResponseEntity.ok().build();
    }
}
