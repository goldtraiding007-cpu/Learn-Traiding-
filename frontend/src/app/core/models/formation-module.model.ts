export interface FormationModuleResponse {
  id: string;
  formationId: string;
  title: string;
  description: string;
  position: number;
  createdAt: string;
  updatedAt: string;
}

export interface FormationModuleRequest {
  title: string;
  description: string;
}

export interface ReorderModulesRequest {
  moduleIds: string[];
}