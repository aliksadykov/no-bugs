package testdata;

public final class TestData {
    // Validation messages
    public static final String DEPOSIT_EXCEED_MAX_SUM_ERROR =
            "Deposit amount cannot exceed 5000";

    public static final String DEPOSIT_LESS_MIN_SUM_ERROR =
            "Deposit amount must be at least 0.01";

    public static final String UNAUTHORIZED_ACCESS_ERROR =
            "Unauthorized access to account";

   public static final String TRANSFER_SUCCESSFUL_MESSAGE =
           "Transfer successful";

    public static final String TRANSFER_LESS_MIN_SUM_ERROR =
            "Transfer amount must be at least 0.01";

    public static final String TRANSFER_EXCEED_MAX_SUM_ERROR =
            "Transfer amount cannot exceed 10000";

    public static final String TRANSFER_INVALID_ERROR =
            "Invalid transfer: insufficient funds or invalid accounts";

    public static final String UPDATE_NAME_SUCCESSFUL_MESSAGE =
            "Profile updated successfully";

    public static final String UPDATE_NAME_ERROR_MESSAGE =
            "Name must contain two words with letters only";

    // Deposit/Transfer amounts
    public static final float VALID_MIN_SUM = 0.01f;
    public static final float ZERO_SUM = 0.00f;
    public static final float NEGATIVE_SUM = -0.01f;
    public static final float MAX_DEPOSIT_SUM = 5000.00f;
    public static final float DEFAULT_SUM = 10.00f;
    public static final float MAX_TRANSFER_SUM = 10000.00f;


    public static final int NON_EXISTING_ACCOUNT = 999999999;




}
