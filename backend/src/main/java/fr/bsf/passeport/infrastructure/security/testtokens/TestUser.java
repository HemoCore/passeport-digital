package fr.bsf.passeport.infrastructure.security.testtokens;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import fr.bsf.passeport.domain.model.Role;

/** Fictitious users, at least one per role. */
public enum TestUser {
    // Same people as the accounts of bsf-auth, except Adam. Inès follows MAALSI, Alice and Hugo follow M2I
    ALICE("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c", "Alice", "Martin", Role.ALTERNANT),
    HUGO("7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d", "Hugo", "Nguyen", Role.ALTERNANT),
    INES("b17e2b3f-5c4d-4e6f-8a8b-8c9d0e1f2a3b", "Inès", "Laurent", Role.ALTERNANT),
    CLAIRE("2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e", "Claire", "Durand", Role.TUTEUR),
    DAVID("3e9c4f5d-7a6b-4c8d-9e0f-0a1b2c3d4e5f", "David", "Leroy", Role.REFERENT_M2I),
    FANNY("5a1e6b7f-9c8d-4e0f-9a2b-2c3d4e5f6a7b", "Fanny", "Moreau", Role.RESPONSABLE_PEDAGOGIQUE, Role.PORTEUR),
    GABRIEL("8d4b9e0c-2f1a-4b3c-9d5e-5f6a7b8c9d0e", "Gabriel", "Simon", Role.REFERENT_MAALSI),
    EMILIE("6b2f7c8a-0d9e-4f1a-8b3c-3d4e5f6a7b8c", "Émilie", "Robert", Role.PORTEUR),
    LEO("9e5c0f1d-3a2b-4c4d-8e6f-6a7b8c9d0e1f", "Léo", "Garnier", Role.EXPERT),
    ADAM("9e52afb3-30c1-4c4d-9e6f-6a7b8c9d0e1f", "Adam", "Faure", Role.ADMINISTRATEUR);

    private final UUID id;
    private final String firstName;
    private final String lastName;
    private final List<Role> roles;

    TestUser(String id, String firstName, String lastName, Role... roles) {
        this.id = UUID.fromString(id);
        this.firstName = firstName;
        this.lastName = lastName;
        this.roles = List.of(roles);
    }

    static Optional<TestUser> named(String name) {
        return Arrays.stream(values()).filter(user -> user.name().equalsIgnoreCase(name)).findFirst();
    }

    UUID id() {
        return id;
    }

    String firstName() {
        return firstName;
    }

    String lastName() {
        return lastName;
    }

    String email() {
        // From the constant, which has no accent
        return (name() + "." + lastName).toLowerCase() + "@exemple.test";
    }

    List<String> roleCodes() {
        return roles.stream().map(Role::name).toList();
    }
}
