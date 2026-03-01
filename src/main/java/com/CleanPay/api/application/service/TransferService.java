package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.TransferUseCases;
import com.CleanPay.api.application.usecase.dto.TransferCommand;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransferRepository;
import jakarta.transaction.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class TransferService implements TransferUseCases {

    private final TransactionService transactionService;
    private final TransferRepository transferRepository;
    private final AccountRepository accountRepository;

    public TransferService(TransactionService transactionService,
                           TransferRepository transferRepository,
                           AccountRepository accountRepository) {
        this.transactionService = transactionService;
        this.transferRepository = transferRepository;
        this.accountRepository = accountRepository;
    }


    @Transactional
    @Override
    public Transfer create(TransferCommand command) {
        if (command.sourceId().equals(command.targetId())) {
            throw new BusinessException("Não é permitido transferir para a mesma conta.");
        }

        UUID firstId = command.sourceId().compareTo(command.targetId()) < 0
                ? command.sourceId() : command.targetId();

        UUID secondId = firstId.equals(command.sourceId()) ?
                command.targetId() : command.sourceId();

        Account firstAccount = getAccountWithLock(firstId);
        Account secondAccount = getAccountWithLock(secondId);

        Account source = firstAccount.getId().equals(command.sourceId())
                ? firstAccount : secondAccount;

        Account target = firstAccount.getId().equals(command.targetId())
                ? firstAccount : secondAccount;

        source.debit(command.amount());
        target.credit(command.amount());

        Transfer transfer = Transfer.builder()
                .id(UUID.randomUUID())
                .sourceAccountId(source.getId())
                .targetAccountId(target.getId())
                .amount(command.amount())
                .status(TransferStatus.COMPLETED)
                .createdAt(OffsetDateTime.now())
                .build();

        accountRepository.saveAll(List.of(source, target));
        transferRepository.save(transfer);

        transactionService.registerWithTransfer(
                source,
                command.amount(),
                TransactionType.TRANSFER_OUT,
                "Transferência para " + command.targetId(),
                transfer.getId()
        );

        transactionService.registerWithTransfer(
                target,
                command.amount(),
                TransactionType.TRANSFER_IN,
                "Recebido de " + command.sourceId(),
                transfer.getId()
        );


        return transfer;
    }

    private Account getAccountWithLock(UUID id) {
        return accountRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta"));
    }
}
