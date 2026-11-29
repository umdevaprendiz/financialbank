package com.example.financialbank.exception;

import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

// Centraliza a resposta de erro da API inteira, num formato só: {"error": "..."}
// (ou {"error": "...", "fields": {...}} pra validação). Nenhuma resposta leva stacktrace
// nem mensagem interna de biblioteca: só textos escritos aqui ou nas nossas exceções.
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(Map.of(
            "error", "Dados inválidos",
            "fields", fieldErrors
        ));
    }

    // JSON malformado, tipo errado num campo, enum inexistente: erro de quem chamou (400), não 500.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido.");
    }

    // Ex.: /api/admin/users/abc, onde se espera um número.
    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(TypeMismatchException ex) {
        return error(HttpStatus.BAD_REQUEST, "Parâmetro inválido na requisição.");
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, String>> handleBusiness(BusinessException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(EntityNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // A mensagem padrão do NoSuchElementException ("No value present") não é para o usuário.
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNoSuchElement(NoSuchElementException ex) {
        return error(HttpStatus.NOT_FOUND, "Recurso não encontrado.");
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<Map<String, String>> handleTooManyRequests(TooManyRequestsException ex) {
        return error(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
    }

    @ExceptionHandler({SecurityException.class, AccessDeniedException.class})
    public ResponseEntity<Map<String, String>> handleForbidden(RuntimeException ex) {
        return error(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    // Restrição do banco (índice único, chave estrangeira) que escapou das checagens dos
    // services, normalmente por duas requisições iguais ao mesmo tempo. A mensagem do banco
    // cita tabela e coluna: fica só no log.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleConflict(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade no banco: {}", ex.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "Conflito ao salvar os dados. Tente novamente.");
    }

    // Erros do próprio Spring MVC já sabem o status certo (404 rota inexistente, 405 método
    // errado, 415 Content-Type errado, 400 parâmetro faltando...). Antes eles caíam no handler
    // genérico e viravam 500, enchendo o log de ERROR por causa de requisição mal feita.
    // Qualquer outra coisa é bug: 500 genérico, e o detalhe vai só para o log.
    // A pessoa fechou a aba (ou a conexão caiu) com uma resposta ainda aberta, o normal nas
    // notificações ao vivo (SSE). Não há para quem responder e não é falha do servidor: sem
    // ERROR no log e sem tentar escrever um JSON numa conexão que já fechou.
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleClientGone(AsyncRequestNotUsableException ex) {
        log.debug("Cliente desconectou: {}", ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleUnexpected(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatusCode status = errorResponse.getStatusCode();
            if (status.is4xxClientError()) {
                return ResponseEntity.status(status)
                    .headers(errorResponse.getHeaders()) // ex.: "Allow" no 405
                    .body(Map.of("error", clientErrorMessage(status)));
            }
        }
        log.error("Erro inesperado", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno inesperado.");
    }

    private static String clientErrorMessage(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Método não permitido nesta rota.";
            case 406 -> "Formato de resposta não suportado.";
            case 413 -> "Requisição grande demais.";
            case 415 -> "Tipo de conteúdo não suportado. Envie application/json.";
            default -> "Requisição inválida.";
        };
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
