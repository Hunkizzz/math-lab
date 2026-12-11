package org.example.interviewlab.jdoc;

import org.example.interviewlab.AppContext;
import org.example.interviewlab.jdoc.integration.ExistingContentDocumentRepository;
import org.example.interviewlab.jdoc.storage.ClasspathDocumentRepository;
import org.example.interviewlab.jdoc.storage.CompositeDocumentRepository;
import org.example.interviewlab.jdoc.storage.DocumentRepository;
import org.example.interviewlab.jdoc.storage.FileDocumentRepository;

import java.util.List;

/** Standard repository composition used by the shell and tests. */
public final class JDocRepositories {

    private JDocRepositories() {
    }

    public static DocumentRepository create(AppContext context) {
        return new CompositeDocumentRepository(List.of(
                new ClasspathDocumentRepository(),
                new FileDocumentRepository(context.home().resolve("jdoc")),
                new ExistingContentDocumentRepository(context.content())));
    }
}
