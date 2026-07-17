import axios from 'axios';

const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

const api = axios.create({ baseURL: BASE_URL });

/**
 * Uploads a resume file + job description text, returns the full analysis.
 * @param {File} resumeFile
 * @param {string} jobDescription
 */
export async function analyzeResume(resumeFile, jobDescription) {
  const formData = new FormData();
  formData.append('resume', resumeFile);
  formData.append('jobDescription', jobDescription);

  const { data } = await api.post('/resume/analyze', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data;
}

export async function fetchReports() {
  const { data } = await api.get('/resume/reports');
  return data;
}

export async function fetchReportById(id) {
  const { data } = await api.get(`/resume/reports/${id}`);
  return data;
}

export async function deleteReport(id) {
  await api.delete(`/resume/reports/${id}`);
}

export default api;
