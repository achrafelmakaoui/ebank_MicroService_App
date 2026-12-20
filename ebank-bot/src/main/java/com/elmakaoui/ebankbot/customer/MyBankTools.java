package com.elmakaoui.ebankbot.customer;

import com.elmakaoui.ebankbot.mcp.McpToolCaller;
import org.springframework.ai.tool.annotation.Tool;
import tools.jackson.core.type.TypeReference;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

// Given to the AI model when it talks to a customer. The tools have no customer id to fill in:
// the model can only read the data of the person who is writing.
public class MyBankTools {
    private static final String UNAVAILABLE = "The service is unavailable, ask the customer to try again later";

    private final McpToolCaller mcp;
    private final Supplier<CustomerIdentity> identity;

    MyBankTools(McpToolCaller mcp, Supplier<CustomerIdentity> identity) {
        this.mcp = mcp;
        this.identity = identity;
    }

    @Tool(description = "List the bank accounts of the customer who is writing, with their type and balance in MAD")
    public Object getMyAccounts() {
        return forCustomer(id -> mcp.call(McpToolCaller.EBANK_SERVICE, "getBankAccountsByCustomer",
                Map.of("customerId", id), new TypeReference<Object>() {
                }));
    }

    @Tool(description = "Get the profile (name, email) of the customer who is writing")
    public Object getMyProfile() {
        return forCustomer(id -> mcp.call(McpToolCaller.CUSTOMER_SERVICE, "findCustomerById",
                Map.of("id", id), new TypeReference<Object>() {
                }));
    }

    private Object forCustomer(Function<Long, Optional<Object>> read) {
        CustomerIdentity customer = identity.get();
        return customer.refusal() != null
                ? customer.refusal()
                : read.apply(customer.customerId()).orElse(UNAVAILABLE);
    }
}
