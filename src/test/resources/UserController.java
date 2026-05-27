package com.example.demo.controller;

import org.springframework.web.bind.annotation.*;

/**
 * User management API
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping
    public Result<Page<User>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return Result.success(null);
    }

    @GetMapping("/{id}")
    public Result<User> getUserById(@PathVariable Long id) {
        return Result.success(null);
    }

    @PostMapping
    public Result<User> createUser(@RequestBody CreateUserReq req) {
        return Result.success(null);
    }

    @PutMapping("/{id}")
    public Result<User> updateUser(@PathVariable Long id, @RequestBody UpdateUserReq req) {
        return Result.success(null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        return Result.success(null);
    }

    @PostMapping("/{id}/avatar")
    public Result<String> uploadAvatar(@PathVariable Long id, @RequestHeader String contentType) {
        return Result.success(null);
    }
}

class Result<T> {
    private int code;
    private String message;
    private T data;
    public static <T> Result<T> success(T data) { return null; }
}

class Page<T> {
    private List<T> records;
    private long total;
    private int page;
    private int size;
}

class User {
    private Long id;
    private String username;
    private String email;
    private String role;
    private LocalDateTime createdAt;
}

class CreateUserReq {
    private String username;
    private String email;
    private String password;
    private String role;
}

class UpdateUserReq {
    private String email;
    private String role;
}
