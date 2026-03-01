package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.TransactionsUseCases;
import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
import com.CleanPay.api.domain.repository.TransferRepository;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;


public class TransactionService implements TransactionsUseCases {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;

    public TransactionService(TransactionRepository transactionRepository,
                              AccountRepository accountRepository,
                              TransferRepository transferRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
    }

    @Override
    public Page<Transaction> getStatement(StatementCommand command) {
        if (!accountRepository.existByid(command.accountId())) {
            throw new ResourceNotFoundException("Conta");
        }

        if (command.startDate() != null && command.endDate() != null && command.startDate().isAfter(command.endDate())) {
            throw new BusinessException("A data de início não pode ser posterior à data de fim.");
        }

        Page<Transaction> transactions = this.transactionRepository.findByFilters(
                command.accountId(),
                command.startDate(),
                command.endDate(),
                command.pageable()
        );
        return transactions;
    }

    @Transactional
    @Override
    public void reverse(UUID transactionId) {
        Transaction transaction = this.transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação"));

        if (transaction.getType() == TransactionType.REVERSAL) {
            throw new BusinessException("Não é possível estornar uma transação do tipo REVERSAL");
        }

        if (this.transactionRepository.existsByReversedTransactionId(transactionId)) {
            throw new BusinessException("Transação já estornada");
        }

        Account account = getAccountWithLock(transaction.getAccountId());

        switch (transaction.getType()) {
            case DEPOSIT -> account.debit(transaction.getAmount());
            case WITHDRAWAL -> account.credit(transaction.getAmount());
            case TRANSFER_IN, TRANSFER_OUT -> {
                reverseTransfer(transaction, account);
                return;
            }
            default -> throw new BusinessException("Tipo de transação não suportado para estorno");
        }

        this.accountRepository.save(account);
        registerReversal(account, transaction.getAmount(), "Estorno", transactionId);
    }

    public Transaction register(Account account, BigDecimal amount, TransactionType type, String description) {
        return this.transactionRepository.save(
                Transaction.builder()
                        .accountId(account.getId())
                        .balanceAfter(account.getBalance())
                        .amount(amount)
                        .type(type)
                        .description(description)
                        .build()
        );
    }

    public Transaction registerWithTransfer(Account account, BigDecimal amount, TransactionType type, String description, UUID transferId) {
        return this.transactionRepository.save(
                Transaction.builder()
                        .accountId(account.getId())
                        .balanceAfter(account.getBalance())
                        .amount(amount)
                        .type(type)
                        .description(description)
                        .transferId(transferId)
                        .build()
        );
    }

    private Transaction registerReversal(Account account, BigDecimal amount, String description, UUID reversedTransactionId) {
        return this.transactionRepository.save(
                Transaction.builder()
                        .accountId(account.getId())
                        .balanceAfter(account.getBalance())
                        .amount(amount)
                        .type(TransactionType.REVERSAL)
                        .description(description)
                        .reversedTransactionId(reversedTransactionId)
                        .build()
        );
    }

    private void reverseTransfer(Transaction currentTransaction, Account currentAccount) {

        Transfer transfer = this.transferRepository.findById(currentTransaction.getTransferId())
                .orElseThrow(() -> new ResourceNotFoundException("Transferencia"));

        UUID otherAccountId = currentAccount.getId().equals(transfer.getTargetAccountId())
                ? transfer.getSourceAccountId()
                : transfer.getTargetAccountId();

        Account otherAccount = getAccountWithLock(otherAccountId);

        List<Transaction> originalTransactions = this.transactionRepository.findByTransferId(transfer.getId());

        if (originalTransactions.stream().anyMatch(t -> this.transactionRepository.existsByReversedTransactionId(t.getId()))) {
            throw new BusinessException("Esta transferência já foi estornada.");
        }

        if (currentTransaction.getType() == TransactionType.TRANSFER_IN) {
            currentAccount.debit(currentTransaction.getAmount());
            otherAccount.credit(currentTransaction.getAmount());
        } else { // TRANSFER_OUT
            currentAccount.credit(currentTransaction.getAmount());
            otherAccount.debit(currentTransaction.getAmount());
        }

        this.accountRepository.saveAll(List.of(currentAccount, otherAccount));

        for (Transaction original : originalTransactions) {
            if (original.getAccountId().equals(currentAccount.getId())) {
                registerReversal(currentAccount, currentTransaction.getAmount(), "Estorno", original.getId());
            } else {
                registerReversal(otherAccount, currentTransaction.getAmount(), "Estorno", original.getId());
            }
        }

        transfer.reverse();
        this.transferRepository.save(transfer);
    }

    private Account getAccountWithLock(UUID id) {
        return accountRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta"));
    }
}
