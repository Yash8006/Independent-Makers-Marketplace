package edu.sst.independentmakersmarketplace.exception;

public class DuplicateSellerProfileEmailException extends RuntimeException {
    public DuplicateSellerProfileEmailException() {
        super("Contact email already belongs to another profile");
    }
}
