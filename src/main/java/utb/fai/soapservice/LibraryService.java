package utb.fai.soapservice;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import utb.fai.soapservice.Model.AuthorPersistent;
import utb.fai.soapservice.Model.BookPersistent;
import utb.fai.soapservice.Repository.AuthorRepository;
import utb.fai.soapservice.Repository.BookRepository;

/**
 * Servis obsahujici aplikacni logiky pro praci s daty (knihy a autori)
 */
@Service
public class LibraryService {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private AuthorRepository authorRepository;

    // ------------------------------------------------------------------ autori

    @Transactional(readOnly = true)
    public AuthorPersistent getAuthor(long authorId) {
        return authorRepository.findById(authorId)
                .orElseThrow(() -> new NotFoundException("Author with id " + authorId + " not found"));
    }

    @Transactional
    public AuthorPersistent createAuthor(AuthorPersistent author) {
        validateSingleWord(author.getName(), "name");
        validateSingleWord(author.getSurname(), "surname");
        AuthorPersistent entity = new AuthorPersistent(author.getName().trim(), author.getSurname().trim());
        return authorRepository.save(entity);
    }

    @Transactional
    public void deleteAuthor(long authorId) {
        AuthorPersistent author = getAuthor(authorId);
        // knihy autora se smazou spolecne s nim
        bookRepository.deleteAllInBatch(bookRepository.findByAuthor_Id(authorId));
        authorRepository.deleteById(author.getId());
    }

    // ------------------------------------------------------------------ knihy

    @Transactional(readOnly = true)
    public BookPersistent getBook(long bookId) {
        return bookRepository.findById(bookId)
                .orElseThrow(() -> new NotFoundException("Book with id " + bookId + " not found"));
    }

    @Transactional
    public BookPersistent createBook(BookPersistent book) {
        validateNotBlank(book.getTitle(), "title");
        AuthorPersistent author = resolveAuthor(book.getAuthor());
        return bookRepository.save(new BookPersistent(book.getTitle().trim(), author));
    }

    @Transactional
    public BookPersistent updateBook(long bookId, BookPersistent book) {
        BookPersistent existing = getBook(bookId);
        validateNotBlank(book.getTitle(), "title");
        AuthorPersistent author = resolveAuthor(book.getAuthor());
        existing.setTitle(book.getTitle().trim());
        existing.setAuthor(author);
        return bookRepository.save(existing);
    }

    @Transactional
    public void deleteBook(long bookId) {
        BookPersistent book = getBook(bookId);
        bookRepository.delete(book);
    }

    // ------------------------------------------------------------------ pomocne metody

    private AuthorPersistent resolveAuthor(AuthorPersistent author) {
        if (author == null || author.getId() == null) {
            throw new ValidationException("Book must have an author");
        }
        return authorRepository.findById(author.getId())
                .orElseThrow(() -> new NotFoundException("Author with id " + author.getId() + " not found"));
    }

    private static void validateNotBlank(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new ValidationException("Parameter '" + field + "' must not be empty");
        }
    }

    private static void validateSingleWord(String value, String field) {
        validateNotBlank(value, field);
        if (!value.trim().matches("\\S+")) {
            throw new ValidationException("Parameter '" + field + "' must be a single word");
        }
    }

    // ------------------------------------------------------------------ vyjimky (-> SOAP Fault)

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }
}
