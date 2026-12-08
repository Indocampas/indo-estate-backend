// package com.indocampas.indoestate.users.repository;

// import com.indocampas.indoestate.users.model.User;
// import org.springframework.data.mongodb.repository.MongoRepository;

// import java.util.Optional;
// import com.indocampas.indoestate.users.model.UserRole;

// public interface UserRepository extends MongoRepository<User, String> {

//     Optional<User> findByEmail(String email);

//     boolean existsByEmail(String email);

//     boolean existsByMobile(String mobile);

//     long countByActive(boolean active);

//     long countByRole(UserRole role);
// }
package com.indocampas.indoestate.users.repository;

import com.indocampas.indoestate.users.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import com.indocampas.indoestate.users.model.UserRole;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    long countByActive(boolean active);

    long countByRole(UserRole role);

    java.util.List<User> findByActiveTrueAndRoleIn(java.util.Collection<UserRole> roles);
}
