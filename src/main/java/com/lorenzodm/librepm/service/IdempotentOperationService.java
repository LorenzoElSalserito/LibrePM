package com.lorenzodm.librepm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lorenzodm.librepm.api.exception.BadRequestException;
import com.lorenzodm.librepm.api.exception.ConflictException;
import com.lorenzodm.librepm.core.entity.IdempotentOperation;
import com.lorenzodm.librepm.repository.IdempotentOperationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class IdempotentOperationService {
    private final IdempotentOperationRepository operations;
    private final ObjectMapper json;

    public IdempotentOperationService(IdempotentOperationRepository operations, ObjectMapper json) {
        this.operations = operations;
        this.json = json;
    }

    public String hash(Object payload) {
        try { return digest(json.writeValueAsBytes(payload)); }
        catch (JsonProcessingException error) { throw new IllegalStateException("Impossibile identificare la richiesta", error); }
    }

    public static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public <T> T execute(String actor, String operation, String scope, String key, String requestHash,
                         Supplier<T> create, Function<String, T> reload, Function<T, String> resourceId) {
        if (key == null) return create.get();
        if (!key.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            throw new BadRequestException("Idempotency-Key deve essere un UUID valido");
        }
        String id = hash(List.of(actor, operation, scope, key.toLowerCase(Locale.ROOT)));
        IdempotentOperation previous = operations.findById(id).orElse(null);
        if (previous != null) {
            if (!previous.getRequestHash().equals(requestHash)) {
                throw new ConflictException("Chiave di operazione già usata con dati diversi; nessuna modifica applicata");
            }
            if (previous.getResourceId() == null) throw new ConflictException("Operazione ancora in corso, riprova");
            return reload.apply(previous.getResourceId());
        }
        IdempotentOperation claim = new IdempotentOperation(id, requestHash);
        try { operations.saveAndFlush(claim); }
        catch (DataIntegrityViolationException error) { throw new ConflictException("Operazione già in corso, riprova con la stessa chiave"); }
        T result = create.get();
        claim.setResourceId(resourceId.apply(result));
        operations.saveAndFlush(claim);
        return result;
    }
}
