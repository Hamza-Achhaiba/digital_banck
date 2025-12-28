export interface Client{
  id : number;
  nom : string;
  email : string;
  avatarFilename?: string;
  status?: string; // CREATED | ACTIVATED | SUSPENDED
}
