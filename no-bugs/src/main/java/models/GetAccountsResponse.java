package models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetAccountsResponse extends BaseModel {
    private int id;
    private String accountNumber;
    private float balance;
    private List<TransactionsResponse> transactions;
}
