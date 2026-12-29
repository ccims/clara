import { defineConfig } from 'vitepress'

/**
 * Generates the same heading ids as Python-Markdown did when the site was built with MkDocs,
 * so that existing deep links (e.g. `/setup/#1-prerequisites`) stay valid.
 */
function slugify(heading: string): string {
    return heading
        .normalize('NFKD')
        .replace(/[^\x00-\x7F]/g, '')
        .replace(/[^\w\s-]/g, '')
        .trim()
        .toLowerCase()
        .replace(/[-\s]+/g, '-')
}

export default defineConfig({
    title: 'CLARA',
    description:
        'Cluster Architecture Recovery Assistant - recovers component-based software architectures from applications deployed in Kubernetes clusters.',
    lang: 'en-US',

    base: '/clara/',
    srcDir: 'content',
    cleanUrls: true,
    lastUpdated: true,
    // The guides link to services running on the reader's machine.
    ignoreDeadLinks: 'localhostLinks',

    sitemap: {
        hostname: 'https://ccims.github.io/clara/'
    },

    themeConfig: {
        sidebar: [
            { text: 'Home', link: '/' },
            { text: 'Concept', link: '/concept/' },
            { text: 'Setup', link: '/setup/' },
            { text: 'Configuration', link: '/configuration/' },
            {
                text: 'Aggregation',
                link: '/aggregation/',
                items: [
                    {
                        text: 'Platforms',
                        items: [
                            {
                                text: 'Kubernetes',
                                items: [
                                    { text: 'DNS', link: '/aggregation/platforms/kubernetes/dns/' },
                                    { text: 'API', link: '/aggregation/platforms/kubernetes/api/' },
                                    { text: 'OpenTelemetry', link: '/aggregation/platforms/kubernetes/opentelemetry/' },
                                    { text: 'SBOM', link: '/aggregation/platforms/kubernetes/syft/' }
                                ]
                            }
                        ]
                    }
                ]
            },
            { text: 'Merging', link: '/merging/' },
            { text: 'Filtering', link: '/filtering/' },
            {
                text: 'Export',
                link: '/export/',
                items: [
                    { text: 'SVG', link: '/export/svg/' },
                    { text: 'Gropius', link: '/export/gropius/' }
                ]
            },
            {
                text: 'Validation',
                items: [{ text: 'T2-Reference-Architecture', link: '/validation/t2-reference-architecture/' }]
            }
        ],

        search: {
            provider: 'local'
        },

        socialLinks: [{ icon: 'github', link: 'https://github.com/ccims/clara' }],

        editLink: {
            pattern: 'https://github.com/ccims/clara/edit/main/docs/content/:path',
            text: 'Edit this page on GitHub'
        },

        // Many pages structure their content with h3 and h4 headings only.
        outline: [2, 4],

        footer: {
            message: 'Released under the MIT License.',
            copyright: 'Software Quality and Architecture - University of Stuttgart'
        }
    },

    markdown: {
        lineNumbers: true,
        anchor: { slugify },
        theme: {
            light: 'github-light',
            dark: 'github-dark'
        }
    }
})
