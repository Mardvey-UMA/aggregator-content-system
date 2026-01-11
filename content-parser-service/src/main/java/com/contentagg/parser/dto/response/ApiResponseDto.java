package com.contentagg.parser.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

public class ApiResponseDto<T> {

    @JsonProperty("success")
    private Boolean success;

    @JsonProperty("data")
    private T data;

    @JsonProperty("error")
    private String error;

    @JsonProperty("message")
    private String message;

    @JsonProperty("timestamp")
    private Long timestamp;

    public ApiResponseDto() {
    }

    public ApiResponseDto(Boolean success, T data, String error, String message, Long timestamp) {
        this.success = success;
        this.data = data;
        this.error = error;
        this.message = message;
        this.timestamp = timestamp;
    }

    public static <T> ApiResponseDtoBuilder<T> builder() {
        return new ApiResponseDtoBuilder<>();
    }

    public static <T> ApiResponseDto<T> success(T data) {
        return new ApiResponseDtoBuilder<T>()
                .success(true)
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    public static <T> ApiResponseDto<T> error(String error, String message) {
        return new ApiResponseDtoBuilder<T>()
                .success(false)
                .error(error)
                .message(message)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Long timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ApiResponseDto<?> that = (ApiResponseDto<?>) o;
        return Objects.equals(success, that.success) &&
               Objects.equals(data, that.data) &&
               Objects.equals(error, that.error) &&
               Objects.equals(message, that.message) &&
               Objects.equals(timestamp, that.timestamp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(success, data, error, message, timestamp);
    }

    @Override
    public String toString() {
        return "ApiResponseDto{" +
               "success=" + success +
               ", data=" + data +
               ", error='" + error + '\'' +
               ", message='" + message + '\'' +
               ", timestamp=" + timestamp +
               '}';
    }

    public static class ApiResponseDtoBuilder<T> {
        private Boolean success;
        private T data;
        private String error;
        private String message;
        private Long timestamp;

        public ApiResponseDtoBuilder<T> success(Boolean success) {
            this.success = success;
            return this;
        }

        public ApiResponseDtoBuilder<T> data(T data) {
            this.data = data;
            return this;
        }

        public ApiResponseDtoBuilder<T> error(String error) {
            this.error = error;
            return this;
        }

        public ApiResponseDtoBuilder<T> message(String message) {
            this.message = message;
            return this;
        }

        public ApiResponseDtoBuilder<T> timestamp(Long timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ApiResponseDto<T> build() {
            return new ApiResponseDto<>(success, data, error, message, timestamp);
        }
    }
}
