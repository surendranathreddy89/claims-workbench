import { setupServer } from 'msw/node';

/** Shared MSW server. Tests add their own handlers with server.use(...). */
export const server = setupServer();
