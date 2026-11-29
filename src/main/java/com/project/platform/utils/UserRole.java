package com.project.platform.utils;

import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.exception.CustomException;
import org.springframework.http.HttpStatus;

public final class UserRole {
    private UserRole() {}

    public static boolean isAdmin() {
        CurrentUserDTO user = CurrentUserThreadLocal.getCurrentUser();
        return user != null && "ADMIN".equals(user.getType());
    }

    public static int require(String role) {
        CurrentUserDTO user = CurrentUserThreadLocal.getCurrentUser();
        if (user == null || !role.equals(user.getType())) {
            throw new CustomException(HttpStatus.FORBIDDEN, "当前账号无权执行此操作");
        }
        return user.getId();
    }
}
