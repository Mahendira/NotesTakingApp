package com.notes.api.controller;

import com.notes.api.service.UserService;
import com.notes.api.view.ApiResponseView;
import com.notes.api.view.CreateUserRequest;
import com.notes.api.view.UserView;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<ApiResponseView<UserView>> createUser(@RequestBody CreateUserRequest request) {
        UserView created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseView.ok("User created", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponseView<List<UserView>>> getUsers() {
        return ResponseEntity.ok(ApiResponseView.ok("Users fetched", userService.getAllUsers()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseView<UserView>> getUserById(@PathVariable Long id) {
        return userService.getUserById(id)
                .map(user -> ResponseEntity.ok(ApiResponseView.ok("User fetched", user)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(ApiResponseView.error("User not found: " + id)));
    }
}
