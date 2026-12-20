export interface DiscordLinkStatus {
  linked: boolean;
  discordUsername?: string;
  linkedAt?: string;
}

export interface DiscordLinkCode {
  code: string;
  expiresAt: string;
}
