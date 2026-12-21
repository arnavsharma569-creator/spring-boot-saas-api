package com.arnav.authsystem.service;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.arnav.authsystem.dto.UserInfoDto;
import com.arnav.authsystem.entities.UserInfo;
import com.arnav.authsystem.entities.UserRole;
import com.arnav.authsystem.repository.RoleRepository;
import com.arnav.authsystem.repository.UserRepository;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;

    public UserDetailsServiceImpl(UserRepository userRepository,
                                  PasswordEncoder passwordEncoder, 
                                  RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.roleRepository = roleRepository;

    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        UserInfo user = userRepository.findByUsername(username)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        return new CustomUserDetails(user);
    }
            
    public UserInfo checkIfUserAlreadyExist(UserInfoDto dto) {
        return userRepository.findByUsername(dto.getUsername()).orElse(null);
    }

    private UserInfo createCustomer(String userId, String username, String password, Set<UserRole> roles) {
        UserInfo user = new UserInfo();
        user.setUserId(userId);
        user.setUsername(username);
        user.setPassword(password);
        user.setRoles(roles);
        user.setProviderStatus(com.arnav.authsystem.entities.ProviderStatus.NOT_APPLICABLE);
        return user;
    }

    public Boolean signupUser(UserInfoDto dto) {
        UserInfo existingUser = checkIfUserAlreadyExist(dto);
    
        if (existingUser != null) {
            return false;
        }
    
        UserRole userRole = roleRepository.findByName("ROLE_CUSTOMER")
            .orElseThrow(() -> new RuntimeException("Default role not found"));
    
        String userId = UUID.randomUUID().toString();
    
        Set<UserRole> roles = new HashSet<>();
        roles.add(userRole);
    
        dto.setPassword(passwordEncoder.encode(dto.getPassword()));
    
        UserInfo savedUser = userRepository.save(
            createCustomer(userId, dto.getUsername(), dto.getPassword(), roles)
        );
    
        return true;
    }

     
}
