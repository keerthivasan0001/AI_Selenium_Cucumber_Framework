I am developing an AI-powered Selenium automation framework using Java, Cucumber and Ollama.

Initially, I integrated an AI component to analyze application requirements and generate test cases. These test cases can be translated into Cucumber feature scenarios and Java step definitions as part of the automation workflow.

Once automation execution is completed, Cucumber generates a JSON report containing scenario results and failure details.

I integrated Ollama with Llama 3.1 to analyze failed test scenarios. The AI examines the available exception details, identifies possible root causes, categorizes failures and suggests step-by-step fixes and retesting recommendations.

Finally, I integrated Apache POI to generate an Excel report containing the complete failure analysis.

My next objective is to integrate GitHub and Jenkins to execute the automation suite on a daily schedule and generate reports automatically.
