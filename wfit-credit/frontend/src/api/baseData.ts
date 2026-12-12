import { http, request } from '@/api/http'
import type {
  ClassPayload,
  College,
  CollegePayload,
  ImportResult,
  PageResult,
  SchoolClass,
  Student,
  StudentClassOption,
  StudentCreditDetail,
  StudentQuery,
  Teacher,
  TeacherPayload,
  TeacherQuery,
} from '@/types/api'

const IMPORT_TIMEOUT = 120_000

function upload(url: string, file: File): Promise<ImportResult> {
  const form = new FormData()
  form.append('file', file)
  return request<ImportResult>({ method: 'POST', url, data: form, timeout: IMPORT_TIMEOUT })
}

export function listColleges(): Promise<College[]> {
  return http.get<College[]>('/credit/colleges')
}

export function createCollege(payload: CollegePayload): Promise<College> {
  return http.post<College>('/credit/colleges', payload)
}

export function updateCollege(id: number, payload: CollegePayload): Promise<College> {
  return http.put<College>(`/credit/colleges/${id}`, payload)
}

export function deleteCollege(id: number): Promise<void> {
  return http.delete<void>(`/credit/colleges/${id}`)
}

export function listClasses(params?: { collegeId?: number; grade?: string }): Promise<SchoolClass[]> {
  return http.get<SchoolClass[]>('/credit/classes', params)
}

export function createClass(payload: ClassPayload): Promise<SchoolClass> {
  return http.post<SchoolClass>('/credit/classes', payload)
}

export function updateClass(id: number, payload: ClassPayload): Promise<SchoolClass> {
  return http.put<SchoolClass>(`/credit/classes/${id}`, payload)
}

export function deleteClass(id: number): Promise<void> {
  return http.delete<void>(`/credit/classes/${id}`)
}

export function pageTeachers(params: TeacherQuery): Promise<PageResult<Teacher>> {
  return http.getPage<Teacher>('/credit/teachers', params)
}

export function createTeacher(payload: TeacherPayload): Promise<Teacher> {
  return http.post<Teacher>('/credit/teachers', payload)
}

export function importTeachers(file: File): Promise<ImportResult> {
  return upload('/credit/teachers/import', file)
}

export function pageStudents(params: StudentQuery): Promise<PageResult<Student>> {
  return http.getPage<Student>('/credit/students', params)
}

export function studentClassOptions(): Promise<StudentClassOption[]> {
  return http.get<StudentClassOption[]>('/credit/students/class-options')
}

export function studentCredits(id: number, semesterId?: number): Promise<StudentCreditDetail> {
  return http.get<StudentCreditDetail>(`/credit/students/${id}/credits`, { semesterId })
}

export function importStudents(file: File): Promise<ImportResult> {
  return upload('/credit/students/import', file)
}
