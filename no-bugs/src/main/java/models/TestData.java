package models;

public final class TestData {
    // Deposit validation errors
    public static final String DEPOSIT_EXCEED_MAX_SUM_ERROR =
            "Deposit amount cannot exceed 5000";

    public static final String DEPOSIT_LESS_MIN_SUM_ERROR =
            "Deposit amount must be at least 0.01";

    public static final String UNAUTHORIZED_ACCESS_ERROR =
            "Unauthorized access to account";

    // Deposit amounts
    public static final float VALID_MIN_SUM = 0.01f;
    public static final float ZERO_SUM = 0.00f;
    public static final float NEGATIVE_SUM = -0.01f;
    public static final float MAX_DEPOSIT_SUM = 5000.00f;




}
