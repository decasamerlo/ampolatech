package dev.ampolatech.adapter.in.web.rest;

import dev.ampolatech.adapter.in.web.rest.model.PermissionDto;
import dev.ampolatech.adapter.in.web.rest.model.RoleDto;
import dev.ampolatech.adapter.in.web.rest.model.SignedInUserDto;
import dev.ampolatech.adapter.in.web.rest.model.UserDto;
import dev.ampolatech.domain.Permission;
import dev.ampolatech.domain.Role;
import dev.ampolatech.domain.User;
import dev.ampolatech.port.in.GetSignedInUserQuery;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class UserWebMapper {

  private final PharmacyWebMapper pharmacyMapper;

  SignedInUserDto toDto(GetSignedInUserQuery.Result signedIn) {
    User user = signedIn.user();
    return new SignedInUserDto(
        user.name(),
        roleDtos(user.roles()),
        permissionDtos(signedIn.permissions()),
        pharmacyMapper.toDto(signedIn.pharmacy()));
  }

  UserDto toDto(User user) {
    return new UserDto(user.name());
  }

  // The spec promises the roles in its Role schema's order, and the domain's set promises none. An
  // EnumSet iterates in RoleDto's declaration order, which the generator takes from that schema, so
  // the API's order is made here.
  private static Set<RoleDto> roleDtos(Set<Role> roles) {
    return roles.stream()
        .map(UserWebMapper::roleDto)
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(RoleDto.class)));
  }

  // Each constant written out rather than read with RoleDto.valueOf, so a constant the domain adds
  // fails the compile here until someone decides what the API says about it, and renaming one
  // leaves the API's value as it is.
  private static RoleDto roleDto(Role role) {
    return switch (role) {
      case PHARMACIST -> RoleDto.PHARMACIST;
      case SALES_AGENT -> RoleDto.SALES_AGENT;
    };
  }

  // The spec promises the permissions in its Permission schema's order, as with roleDtos.
  private static Set<PermissionDto> permissionDtos(Set<Permission> permissions) {
    return permissions.stream()
        .map(UserWebMapper::permissionDto)
        .collect(Collectors.toCollection(() -> EnumSet.noneOf(PermissionDto.class)));
  }

  // Each constant written out, as in roleDto.
  private static PermissionDto permissionDto(Permission permission) {
    return switch (permission) {
      case LIST_ORDERS -> PermissionDto.LIST_ORDERS;
      case OPEN_PRESCRIPTION_FILE -> PermissionDto.OPEN_PRESCRIPTION_FILE;
      case REGISTER_ORDER -> PermissionDto.REGISTER_ORDER;
      case REGISTER_PRESCRIPTION -> PermissionDto.REGISTER_PRESCRIPTION;
    };
  }
}
