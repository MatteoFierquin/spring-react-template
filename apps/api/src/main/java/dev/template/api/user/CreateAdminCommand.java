package dev.template.api.user;

import dev.template.api.common.security.Tokens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/**
 * {@code make:admin}: {@code java -jar api.jar --create-admin=me@example.com [--name=Me] [--password=...]}.
 * Creates the user (or promotes an existing one), prints the generated password if none was given,
 * then exits.
 */
@Component
public class CreateAdminCommand implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CreateAdminCommand.class);

    private final UserService users;
    private final ApplicationContext context;

    public CreateAdminCommand(UserService users, ApplicationContext context) {
        this.users = users;
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!args.containsOption("create-admin")) return;
        String email = args.getOptionValues("create-admin").getFirst();
        String name = args.containsOption("name") ? args.getOptionValues("name").getFirst() : "Admin";
        boolean generated = !args.containsOption("password");
        String password = generated
                ? Tokens.generate("").substring(0, 20)
                : args.getOptionValues("password").getFirst();

        boolean created = users.grantAdmin(email, name, password);
        if (created) {
            log.info("Admin {} created{}", email, generated ? " with password: " + password : "");
        } else {
            log.info("Existing user {} is now admin", email);
        }
        System.exit(SpringApplication.exit(context, () -> 0));
    }
}
