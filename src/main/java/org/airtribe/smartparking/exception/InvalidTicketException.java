package org.airtribe.smartparking.exception;

public class InvalidTicketException extends RuntimeException {
    public InvalidTicketException(String ticketId) {
        super("Ticket '" + ticketId + "' is invalid or has already been used.");
    }
}
