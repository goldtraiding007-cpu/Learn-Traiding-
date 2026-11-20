export interface AcceptInvitationRequest {
  token: string;
  password: string;
  confirmPassword: string;
}

export interface AcceptInvitationResponse {
  message: string;
}