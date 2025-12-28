package BK.binom.banquedigitale.web;

import BK.binom.banquedigitale.exceptions.AccountSuspendedException;
import BK.binom.banquedigitale.exceptions.CompteBancaireNotFoundException;
import BK.binom.banquedigitale.exceptions.SoldeNotSufficentException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(CompteBancaireNotFoundException.class)
    public ResponseEntity<?> handleNotFound(CompteBancaireNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }

    @ExceptionHandler(SoldeNotSufficentException.class)
    public ResponseEntity<?> handleInsufficient(SoldeNotSufficentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ex.getMessage());
    }

    @ExceptionHandler(AccountSuspendedException.class)
    public ResponseEntity<?> handleSuspended(AccountSuspendedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ex.getMessage());
    }
}
