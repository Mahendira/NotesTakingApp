package com.notes.api.service;

import com.notes.api.model.AuthProvider;
import com.notes.api.model.User;
import com.notes.api.view.CreateUserRequest;
import com.notes.api.view.UserView;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class UserService {

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    public UserView createUser(CreateUserRequest request) {
        Long id = idGenerator.getAndIncrement();
        AuthProvider provider = "GOOGLE".equalsIgnoreCase(request.authProvider())
                ? AuthProvider.GOOGLE
                : AuthProvider.LOCAL;
        User user = new User(
                id,
                request.username(),
                request.email(),
                request.fullName(),
                "ROLE_USER",
                provider
        );
        users.put(id, user);
        return UserView.from(user);
    }

    public List<UserView> getAllUsers() {
        return users.values().stream()
                .map(UserView::from)
                .toList();
    }

    public Optional<UserView> getUserById(Long id) {
        return Optional.ofNullable(users.get(id)).map(UserView::from);
    }
}
