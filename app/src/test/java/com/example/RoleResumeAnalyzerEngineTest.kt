package com.example

import com.example.data.model.SampleResumeData
import com.example.data.repository.RoleResumeAnalyzerEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoleResumeAnalyzerEngineTest {

    @Test
    fun `different roles and resumes produce distinct companies strengths and weaknesses`() {
        val fullStackSample = SampleResumeData.samples[0] // Senior Full Stack Engineer
        val pmSample = SampleResumeData.samples[1]        // Lead Product Manager
        val aiMlSample = SampleResumeData.samples[2]      // Staff AI / ML Engineer
        val mktSample = SampleResumeData.samples[3]       // Director of Growth Marketing

        val resFullStack = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = fullStackSample.resumeText,
            targetRoleHint = fullStackSample.targetRole,
            experienceLevelHint = fullStackSample.experienceLevel
        )
        val resPm = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = pmSample.resumeText,
            targetRoleHint = pmSample.targetRole,
            experienceLevelHint = pmSample.experienceLevel
        )
        val resAi = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = aiMlSample.resumeText,
            targetRoleHint = aiMlSample.targetRole,
            experienceLevelHint = aiMlSample.experienceLevel
        )
        val resMkt = RoleResumeAnalyzerEngine.analyzeResumeLocally(
            resumeText = mktSample.resumeText,
            targetRoleHint = mktSample.targetRole,
            experienceLevelHint = mktSample.experienceLevel
        )

        val fsCompanies = resFullStack.recommendedCompanies.map { it.companyName }.toSet()
        val pmCompanies = resPm.recommendedCompanies.map { it.companyName }.toSet()
        val aiCompanies = resAi.recommendedCompanies.map { it.companyName }.toSet()
        val mktCompanies = resMkt.recommendedCompanies.map { it.companyName }.toSet()

        assertTrue("FullStack should have 5 companies", fsCompanies.size == 5)
        assertTrue("PM should have 5 companies", pmCompanies.size == 5)
        assertTrue("AI/ML should have 5 companies", aiCompanies.size == 5)
        assertTrue("Growth Marketing should have 5 companies", mktCompanies.size == 5)

        assertNotEquals("PM and AI/ML companies must differ", pmCompanies, aiCompanies)
        assertNotEquals("AI/ML and Marketing companies must differ", aiCompanies, mktCompanies)
        assertNotEquals("FullStack and PM companies must differ", fsCompanies, pmCompanies)

        // Strengths and weaknesses should reflect actual resume/role rather than identical boilerplate
        assertNotEquals(
            "Strengths must differ between AI/ML and Growth Marketing",
            resAi.strengths.map { it.area },
            resMkt.strengths.map { it.area }
        )
        assertNotEquals(
            "Weaknesses must differ between FullStack and PM",
            resFullStack.weaknesses.map { it.area },
            resPm.weaknesses.map { it.area }
        )
        assertFalse(
            "AI/ML courses should not match Growth Marketing courses",
            RoleResumeAnalyzerEngine.getRoleMatchedCourses("Director of Growth Marketing", listOf("HubSpot")) ==
                RoleResumeAnalyzerEngine.getRoleMatchedCourses("Staff AI / ML Engineer", listOf("PyTorch"))
        )
    }

    @Test
    fun `changing target role for same resume adapts company suggestions and missing gaps`() {
        val sample = SampleResumeData.samples[0] // Alex Morgan
        val asAndroid = RoleResumeAnalyzerEngine.analyzeResumeLocally(sample.resumeText, "Android Engineer", "Senior")
        val asSecurity = RoleResumeAnalyzerEngine.analyzeResumeLocally(sample.resumeText, "Cybersecurity Engineer", "Senior")

        assertNotEquals(
            asAndroid.recommendedCompanies.map { it.companyName },
            asSecurity.recommendedCompanies.map { it.companyName }
        )
        assertTrue(
            asSecurity.weaknesses.any { it.area.contains("Security", true) || it.recommendedFix.contains("Cybersecurity", true) || it.area.contains("Missing", true) }
        )
    }

    @Test
    fun `gemini prompt template dynamically injects role domain skills and uniqueness rules`() {
        val aiSample = SampleResumeData.samples[2] // AI / ML
        val mktSample = SampleResumeData.samples[3] // Growth Marketing

        val aiPrompt = com.example.data.repository.ResumeRepository.buildResumeAnalysisPrompt(
            resumeText = aiSample.resumeText,
            targetRoleHint = "Staff AI / ML Engineer",
            experienceLevelHint = "Senior (6-8 Yrs)",
            requestNonce = "req_ai_01"
        )
        val mktPrompt = com.example.data.repository.ResumeRepository.buildResumeAnalysisPrompt(
            resumeText = mktSample.resumeText,
            targetRoleHint = "Director of Growth Marketing",
            experienceLevelHint = "Executive / Director",
            requestNonce = "req_mkt_02"
        )

        assertNotEquals(aiPrompt, mktPrompt)
        assertTrue(aiPrompt.contains("TARGET JOB ROLE: \"Staff AI / ML Engineer\""))
        assertTrue(aiPrompt.contains("Artificial Intelligence & Machine Learning"))
        assertTrue(aiPrompt.contains("PyTorch"))
        assertTrue(aiPrompt.contains("NVIDIA"))
        assertTrue(aiPrompt.contains("ID: req_ai_01"))

        assertTrue(mktPrompt.contains("TARGET JOB ROLE: \"Director of Growth Marketing\""))
        assertTrue(mktPrompt.contains("Growth Marketing, Demand Gen & Brand"))
        assertTrue(mktPrompt.contains("HubSpot"))
        assertTrue(mktPrompt.contains("ID: req_mkt_02"))
    }
}
