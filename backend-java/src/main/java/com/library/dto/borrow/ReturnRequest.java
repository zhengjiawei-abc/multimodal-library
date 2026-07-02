package com.library.dto.borrow;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

@Data
public class ReturnRequest {
    @NotNull(message = "User ID is required")
    private Long userId;

    @NotNull(message = "Book ID is required")
    private Long bookId;
}
