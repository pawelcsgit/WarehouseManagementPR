export interface CreateUserRequestDto {
  username: string;
  password: string;
  enabled: boolean;
  roles: string[];
}
